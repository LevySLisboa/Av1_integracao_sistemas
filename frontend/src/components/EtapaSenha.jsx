import { useState } from 'react';
import { Alert, Button, PasswordInput, Stack, Text, TextInput } from '@mantine/core';
import { api } from '../api.js';
import ErroAlert from './ErroAlert.jsx';

export default function EtapaSenha({ onSucesso, aviso }) {
  const [email, setEmail] = useState('');
  const [senha, setSenha] = useState('');
  const [erro, setErro] = useState(null);
  const [carregando, setCarregando] = useState(false);

  async function enviar(e) {
    e.preventDefault();
    setErro(null);
    setCarregando(true);
    try {
      const usuario = await api.login(email.trim(), senha);
      setSenha('');
      onSucesso(usuario);
    } catch (err) {
      setErro(err);
    } finally {
      setCarregando(false);
    }
  }

  return (
    <form onSubmit={enviar}>
      <Stack gap="md">
        {aviso && (
          <Alert color="green" variant="light">
            {aviso}
          </Alert>
        )}
        <Text size="sm" c="dimmed">
          Entre com o seu email e a sua senha.
        </Text>
        <TextInput
          label="Email"
          type="email"
          autoComplete="username"
          value={email}
          onChange={(e) => setEmail(e.currentTarget.value)}
          required
          autoFocus
        />
        <PasswordInput
          label="Senha"
          autoComplete="current-password"
          value={senha}
          onChange={(e) => setSenha(e.currentTarget.value)}
          required
        />
        <ErroAlert erro={erro} />
        <Button type="submit" loading={carregando} fullWidth>
          Entrar
        </Button>
      </Stack>
    </form>
  );
}
