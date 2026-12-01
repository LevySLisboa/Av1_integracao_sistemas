import { useCallback, useEffect, useMemo, useState } from 'react';
import { Alert, Center, Loader, Stack, Table, Tabs, Text } from '@mantine/core';
import { api } from '../api.js';
import { RECURSOS } from './admin/config.js';
import Recurso from './admin/Recurso.jsx';
import CalendarioModal from './CalendarioModal.jsx';
import ErroAlert from './ErroAlert.jsx';
import Resumo, { resumir } from './Resumo.jsx';

export default function ProfessorArea({ usuario }) {
  const [dados, setDados] = useState(null); // { provas, alunos, meu }
  const [erro, setErro] = useState(null);
  const [calendario, setCalendario] = useState(null);

  const carregar = useCallback(async () => {
    try {
      const [provas, alunos, meu] = await Promise.all([
        api.listar('/provas'),
        api.listar('/alunos'),
        api.listar(`/professor/${usuario.matricula}`),
      ]);
      setDados({ provas, alunos, meu });
      setErro(null);
    } catch (e) {
      setErro(e);
    }
  }, [usuario.matricula]);

  useEffect(() => {
    if (usuario.matricula) carregar();
  }, [usuario.matricula, carregar]);

  // Provas do professor: o campo "professor" é fixo (ele mesmo), então sai do formulário.
  const cfg = useMemo(() => {
    const base = RECURSOS.provas;
    return {
      ...base,
      colunas: base.colunas.filter(([rotulo]) => rotulo !== 'Professor'),
      campos: base.campos.filter((c) => c.nome !== 'professor'),
      extraPayload: () => ({ professor: { id: dados?.meu?.id } }),
    };
  }, [dados]);

  if (!usuario.matricula) {
    return (
      <Alert color="yellow" variant="light" title="Conta sem vínculo">
        Sua conta ainda não está ligada a um cadastro de professor. Peça ao administrador.
      </Alert>
    );
  }
  if (erro) return <ErroAlert erro={erro} />;
  if (!dados) {
    return (
      <Center py="xl">
        <Loader size="sm" />
      </Center>
    );
  }

  const { media, proxima } = resumir(dados.provas);

  return (
    <Stack gap="md">
      <Resumo
        itens={[
          ['Minhas provas', dados.provas.length],
          ['Média das notas', media == null ? '—' : media.toFixed(1)],
          ['Próxima aplicação', proxima ? proxima.dataAplicacao : '—', proxima?.disciplina],
        ]}
      />
      <Tabs defaultValue="provas">
        <Tabs.List>
          <Tabs.Tab value="provas">Minhas provas</Tabs.Tab>
          <Tabs.Tab value="alunos">Alunos</Tabs.Tab>
        </Tabs.List>

        <Tabs.Panel value="provas" pt="md">
          <Recurso
            cfg={cfg}
            lista={dados.provas}
            contexto={{ alunos: dados.alunos, professores: [] }}
            onMudou={carregar}
            acoes={[{ rotulo: 'Calendário', onClick: (r) => setCalendario(r.id) }]}
          />
        </Tabs.Panel>

        <Tabs.Panel value="alunos" pt="md">
          <Table.ScrollContainer minWidth={560}>
            <Table striped verticalSpacing="xs" fz="sm">
              <Table.Thead>
                <Table.Tr>
                  {['Matrícula', 'Nome', 'Email', 'Curso', 'Sem.'].map((h) => (
                    <Table.Th key={h}>{h}</Table.Th>
                  ))}
                </Table.Tr>
              </Table.Thead>
              <Table.Tbody>
                {dados.alunos.map((a) => (
                  <Table.Tr key={a.id}>
                    <Table.Td>{a.matricula}</Table.Td>
                    <Table.Td>{a.nome}</Table.Td>
                    <Table.Td>{a.email}</Table.Td>
                    <Table.Td>{a.curso}</Table.Td>
                    <Table.Td>{a.semestreDeReferencia}</Table.Td>
                  </Table.Tr>
                ))}
              </Table.Tbody>
            </Table>
          </Table.ScrollContainer>
          <Text size="xs" c="dimmed" mt="xs">
            Visão resumida: dados pessoais dos alunos (CPF, telefone) ficam restritos ao administrador.
          </Text>
        </Tabs.Panel>
      </Tabs>
      <CalendarioModal provaId={calendario} onClose={() => setCalendario(null)} />
    </Stack>
  );
}
