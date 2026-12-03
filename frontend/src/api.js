// Cliente da API com JWT.
// - access token (curto): só em memória, enviado em "Authorization: Bearer ..."
// - refresh token: guardado no localStorage; troca por novos tokens quando o access expira (401)

const semBarra = (url) => url.replace(/\/$/, '');
// Sistema 1: API de provas (login, alunos, professores, provas, integração com a BrasilAPI)
const BASE = semBarra(import.meta.env.VITE_API_URL || 'http://localhost:8080');
// Sistema 2: serviço de notificações e auditoria (recebe eventos da API de provas)
const BASE_NOTIFICACOES = semBarra(import.meta.env.VITE_NOTIFICACOES_URL || 'http://localhost:8082');
// Os dois validam o MESMO access token JWT (emitido pela API de provas)
const baseDe = (path) => (/^\/(notificacoes|auditoria)(\/|\?|$)/.test(path) ? BASE_NOTIFICACOES : BASE);
const CHAVE_REFRESH = 'provas.refresh';

let accessToken = null;
let renovando = null; // evita várias renovações simultâneas
let aoExpirarSessao = null;

export class ApiError extends Error {
  constructor(status, body) {
    super(body?.mensagem || `Erro ${status}`);
    this.status = status;
    this.body = body;
  }
}

const lerRefresh = () => {
  try {
    return localStorage.getItem(CHAVE_REFRESH);
  } catch {
    return null;
  }
};
const guardarRefresh = (valor) => {
  try {
    if (valor) localStorage.setItem(CHAVE_REFRESH, valor);
    else localStorage.removeItem(CHAVE_REFRESH);
  } catch {
    /* armazenamento indisponível: segue só com a sessão em memória */
  }
};
const limparSessao = () => {
  accessToken = null;
  guardarRefresh(null);
};
const aplicar = (dados) => {
  accessToken = dados.accessToken;
  guardarRefresh(dados.refreshToken);
};

async function lerCorpo(res) {
  const texto = await res.text();
  try {
    return texto ? JSON.parse(texto) : null;
  } catch {
    return texto;
  }
}

/** Troca o refresh token por um novo par de tokens. Devolve os dados ou null. */
function renovar() {
  if (renovando) return renovando;
  const refreshToken = lerRefresh();
  if (!refreshToken) return Promise.resolve(null);

  renovando = (async () => {
    try {
      const res = await fetch(`${BASE}/auth/refresh`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ refreshToken }),
      });
      if (!res.ok) {
        limparSessao(); // refresh inválido ou expirado: precisa logar de novo
        return null;
      }
      const dados = await res.json();
      aplicar(dados);
      return dados;
    } catch {
      return null; // sem rede: mantém o refresh para tentar depois
    } finally {
      renovando = null;
    }
  })();
  return renovando;
}

/** Faz a chamada e devolve { status, ok, data } sem lançar erro (útil para mostrar 401/403). */
export async function bruto(path, { method = 'GET', body, semAuth = false, jaRenovou = false } = {}) {
  const headers = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (accessToken && !semAuth) headers.Authorization = `Bearer ${accessToken}`;

  try {
    const res = await fetch(`${baseDe(path)}${path}`, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });

    if (res.status === 401 && !semAuth) {
      if (!jaRenovou && (await renovar())) {
        return bruto(path, { method, body, jaRenovou: true }); // repete com o token novo
      }
      limparSessao();
      if (aoExpirarSessao) aoExpirarSessao();
    }
    return { status: res.status, ok: res.ok, data: await lerCorpo(res), headers: res.headers };
  } catch {
    return {
      status: 0,
      ok: false,
      data: { mensagem: 'Não foi possível conectar à API. Verifique se o back-end está no ar.' },
    };
  }
}

async function chamar(path, opcoes) {
  const r = await bruto(path, opcoes);
  if (!r.ok) throw new ApiError(r.status, r.data);
  return r.data;
}

export const api = {
  /** Chamado quando a sessão não pode mais ser renovada (volta para a tela de login). */
  aoExpirar: (fn) => {
    aoExpirarSessao = fn;
  },

  login: async (email, senha) => {
    const dados = await chamar('/auth/login', { method: 'POST', body: { email, senha }, semAuth: true });
    aplicar(dados);
    return dados.usuario;
  },

  /** Ao abrir a página: tenta recuperar a sessão com o refresh token salvo. */
  restaurar: async () => (await renovar())?.usuario ?? null,

  logout: async () => {
    const refreshToken = lerRefresh();
    try {
      if (refreshToken) {
        await chamar('/auth/logout', { method: 'POST', body: { refreshToken }, semAuth: true });
      }
    } finally {
      limparSessao();
    }
  },

  alterarSenha: (senhaAtual, novaSenha) =>
    chamar('/auth/alterar-senha', { method: 'POST', body: { senhaAtual, novaSenha } }),
  me: () => chamar('/auth/me'),
  testar: (path) => bruto(path),
  listar: (path) => chamar(path),
  listarAuditoria: async ({ pagina, tipo }) => {
    const params = new URLSearchParams({ limite: '200', pagina: String(pagina) });
    if (tipo) params.set('tipo', tipo);
    const resposta = await bruto(`/auditoria?${params}`);
    if (!resposta.ok) throw new ApiError(resposta.status, resposta.data);
    return {
      eventos: resposta.data,
      temProxima: resposta.headers.get('X-Has-Next-Page') === 'true',
    };
  },
  criar: (path, body) => chamar(path, { method: 'POST', body }),
  editar: (path, body) => chamar(path, { method: 'PUT', body }),
  remover: (path) => chamar(path, { method: 'DELETE' }),
};
