import { useState } from 'react';
import { Button, PasswordInput, Stack, Text } from '@mantine/core';
import { api } from '../api.js';
import ErroAlert from './ErroAlert.jsx';

export default function MinhaConta({ onSenhaAlterada }) {
  const [atual, setAtual] = useState('');
  const [nova, setNova] = useState('');
  const [confirmar, setConfirmar] = useState('');
  const [erro, setErro] = useState(null);
  const [salvando, setSalvando] = useState(false);

  async function enviar(e) {
    e.preventDefault();
    setErro(null);
    if (nova !== confirmar) {
      setErro({ message: 'A confirmação não confere com a nova senha.' });
      return;
    }
    setSalvando(true);
    try {
      await api.alterarSenha(atual, nova);
      await api.logout().catch(() => {}); // o servidor já encerrou as sessões
      onSenhaAlterada();
    } catch (err) {
      setErro(err);
    } finally {
      setSalvando(false);
    }
  }

  return (
    <form onSubmit={enviar}>
      <Stack gap="sm" maw={420}>
        <Text size="sm" c="dimmed">
          Ao trocar a senha, todas as suas sessões são encerradas e você entra de novo.
        </Text>
        <PasswordInput label="Senha atual" autoComplete="current-password" value={atual} onChange={(e) => setAtual(e.currentTarget.value)} required />
        <PasswordInput label="Nova senha (mín. 10 caracteres)" autoComplete="new-password" value={nova} onChange={(e) => setNova(e.currentTarget.value)} required />
        <PasswordInput label="Confirmar nova senha" autoComplete="new-password" value={confirmar} onChange={(e) => setConfirmar(e.currentTarget.value)} required />
        <ErroAlert erro={erro} />
        <Button type="submit" loading={salvando}>
          Alterar senha
        </Button>
      </Stack>
    </form>
  );
}
