import { useEffect, useState } from 'react';
import { Accordion, Box, Center, Container, Loader, Paper, Stack, Text, Title } from '@mantine/core';
import { api } from './api.js';
import EtapaSenha from './components/EtapaSenha.jsx';
import Painel from './components/Painel.jsx';

export default function App() {
  const [etapa, setEtapa] = useState('carregando'); // carregando | senha | logado
  const [usuario, setUsuario] = useState(null);
  const [aviso, setAviso] = useState(null);

  useEffect(() => {
    // Se a sessão não puder mais ser renovada, volta para o login.
    api.aoExpirar(() => {
      setUsuario(null);
      setEtapa('senha');
    });
    // Ao abrir (ou recarregar) a página, tenta recuperar a sessão com o refresh token salvo.
    api
      .restaurar()
      .then((u) => {
        if (u) {
          setUsuario(u);
          setEtapa('logado');
        } else {
          setEtapa('senha');
        }
      })
      .catch(() => setEtapa('senha'));
  }, []);

  const largo = etapa === 'logado';

  return (
    <Box
      mih="100vh"
      py={{ base: 'md', sm: 48 }}
      style={{ background: 'light-dark(var(--mantine-color-tinta-0), var(--mantine-color-dark-8))' }}
    >
      <Container size={largo ? 1100 : 520}>
        <Stack gap="lg">
          <div>
            <Title order={1} size="h2">
              Sistema de Provas
            </Title>
            <Text c="dimmed" size="sm">
              Alunos, professores e provas em um só lugar.
            </Text>
          </div>

          <Paper withBorder shadow="sm" p={{ base: 'md', sm: 'xl' }} radius="lg">
            {etapa === 'carregando' && (
              <Center py="xl">
                <Loader size="sm" />
              </Center>
            )}
            {etapa === 'senha' && (
              <EtapaSenha
                aviso={aviso}
                onSucesso={(u) => {
                  setUsuario(u);
                  setEtapa('logado');
                }}
              />
            )}
            {etapa === 'logado' && (
              <Painel
                usuario={usuario}
                onSair={() => {
                  setUsuario(null);
                  setEtapa('senha');
                }}
                onSenhaAlterada={() => {
                  setUsuario(null);
                  setAviso('Senha alterada com sucesso. Entre com a nova senha.');
                  setEtapa('senha');
                }}
              />
            )}
          </Paper>

          <Accordion variant="contained" radius="md">
            <Accordion.Item value="fluxo">
              <Accordion.Control>Como funciona o login (JWT)</Accordion.Control>
              <Accordion.Panel>
                <Text size="sm">
                  1. <code>POST /auth/login</code> devolve um <b>access token</b> (JWT, 15 min) e um{' '}
                  <b>refresh token</b>.
                  <br />
                  2. O access token fica só em memória e vai em cada chamada, no header{' '}
                  <code>Authorization: Bearer …</code>.
                  <br />
                  3. Quando ele expira (401), o front usa o refresh token em <code>POST /auth/refresh</code> e
                  recebe um par novo. O refresh antigo é revogado.
                  <br />
                  4. <code>POST /auth/logout</code> revoga o refresh token.
                </Text>
              </Accordion.Panel>
            </Accordion.Item>
          </Accordion>
        </Stack>
      </Container>
    </Box>
  );
}
