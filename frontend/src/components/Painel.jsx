import { useState } from 'react';
import { Badge, Button, Group, Stack, Tabs, Text, Title } from '@mantine/core';
import { api } from '../api.js';
import Auditoria from './admin/Auditoria.jsx';
import Gerenciar from './admin/Gerenciar.jsx';
import AlunoArea from './AlunoArea.jsx';
import MinhaConta from './MinhaConta.jsx';
import Notificacoes from './Notificacoes.jsx';
import ProfessorArea from './ProfessorArea.jsx';
import TesteEndpoints from './TesteEndpoints.jsx';

const COR_PAPEL = { ADMIN: 'grape', PROFESSOR: 'blue', ALUNO: 'teal' };

export default function Painel({ usuario, onSair, onSenhaAlterada }) {
  const [saindo, setSaindo] = useState(false);

  async function sair() {
    setSaindo(true);
    try {
      await api.logout();
    } finally {
      onSair();
    }
  }

  // Cada perfil enxerga só as abas que fazem sentido para ele.
  const abas = {
    ADMIN: [
      ['gerenciar', 'Gerenciar', <Gerenciar />],
      ['auditoria', 'Auditoria', <Auditoria />],
      ['testar', 'Testar endpoints', <TesteEndpoints />],
    ],
    PROFESSOR: [['provas', 'Minha área', <ProfessorArea usuario={usuario} />]],
    ALUNO: [['provas', 'Minha área', <AlunoArea usuario={usuario} />]],
  }[usuario.papel] || [];
  abas.push(['conta', 'Minha conta', <MinhaConta onSenhaAlterada={onSenhaAlterada} />]);

  return (
    <Stack gap="md">
      <Group justify="space-between" align="flex-start">
        <div>
          <Title order={3}>Olá, {usuario.nome}</Title>
          <Text size="sm" c="dimmed">
            {usuario.email}
            {usuario.matricula ? ` · matrícula ${usuario.matricula}` : ''}
          </Text>
        </div>
        <Group gap="sm">
          {usuario.papel === 'ALUNO' && <Notificacoes />}
          <Badge color={COR_PAPEL[usuario.papel] || 'gray'} size="lg" variant="light">
            {usuario.papel}
          </Badge>
        </Group>
      </Group>

      <Tabs defaultValue={abas[0][0]} keepMounted={false}>
        <Tabs.List>
          {abas.map(([valor, rotulo]) => (
            <Tabs.Tab key={valor} value={valor}>
              {rotulo}
            </Tabs.Tab>
          ))}
        </Tabs.List>
        {abas.map(([valor, , conteudo]) => (
          <Tabs.Panel key={valor} value={valor} pt="md">
            {conteudo}
          </Tabs.Panel>
        ))}
      </Tabs>

      <Button variant="default" onClick={sair} loading={saindo}>
        Sair
      </Button>
    </Stack>
  );
}
