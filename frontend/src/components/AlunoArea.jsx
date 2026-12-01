import { useEffect, useState } from 'react';
import { Alert, Button, Center, Loader, Paper, SimpleGrid, Stack, Table, Tabs, Text } from '@mantine/core';
import { api } from '../api.js';
import CalendarioModal from './CalendarioModal.jsx';
import ErroAlert from './ErroAlert.jsx';
import Resumo, { resumir } from './Resumo.jsx';

const CAMPOS = [
  ['Matrícula', 'matricula'], ['Nome', 'nome'], ['Email', 'email'], ['Curso', 'curso'],
  ['Semestre', 'semestreDeReferencia'], ['Média geral', 'pontuacaoMediaGeral'], ['Telefone', 'telefone'],
  ['CPF/CNPJ', 'cpfCnpj'], ['Nascimento', 'dataNascimento'],
];

export default function AlunoArea({ usuario }) {
  const [provas, setProvas] = useState(null);
  const [cadastro, setCadastro] = useState(null);
  const [erro, setErro] = useState(null);
  const [calendario, setCalendario] = useState(null);

  useEffect(() => {
    Promise.all([
      api.listar('/provas'),
      usuario.matricula ? api.listar(`/alunos/${usuario.matricula}`) : Promise.resolve(null),
    ])
      .then(([p, c]) => {
        setProvas(p);
        setCadastro(c);
      })
      .catch(setErro);
  }, [usuario.matricula]);

  if (erro) return <ErroAlert erro={erro} />;
  if (!provas) {
    return (
      <Center py="xl">
        <Loader size="sm" />
      </Center>
    );
  }
  if (!usuario.matricula) {
    return (
      <Alert color="yellow" variant="light" title="Conta sem vínculo">
        Sua conta ainda não está ligada a um cadastro de aluno. Peça ao administrador.
      </Alert>
    );
  }

  const { media, proxima } = resumir(provas);

  return (
    <Stack gap="md">
      <Resumo
        itens={[
          ['Provas', provas.length],
          ['Média das notas', media == null ? '—' : media.toFixed(1)],
          ['Próxima prova', proxima ? proxima.dataAplicacao : '—', proxima?.disciplina],
        ]}
      />
      <Tabs defaultValue="provas">
        <Tabs.List>
          <Tabs.Tab value="provas">Minhas provas</Tabs.Tab>
          <Tabs.Tab value="cadastro">Meu cadastro</Tabs.Tab>
        </Tabs.List>

        <Tabs.Panel value="provas" pt="md">
          <Table.ScrollContainer minWidth={600}>
            <Table striped highlightOnHover verticalSpacing="xs" fz="sm">
              <Table.Thead>
                <Table.Tr>
                  {['Disciplina', 'AV', 'Nota', 'Turma', 'Professor', 'Aplicação', ''].map((h) => (
                    <Table.Th key={h}>{h}</Table.Th>
                  ))}
                </Table.Tr>
              </Table.Thead>
              <Table.Tbody>
                {provas.length === 0 && (
                  <Table.Tr>
                    <Table.Td colSpan={7}>
                      <Text size="sm" c="dimmed" ta="center">
                        Você ainda não tem provas.
                      </Text>
                    </Table.Td>
                  </Table.Tr>
                )}
                {provas.map((p) => (
                  <Table.Tr key={p.id}>
                    <Table.Td>{p.disciplina}</Table.Td>
                    <Table.Td>{p.av}</Table.Td>
                    <Table.Td>{p.nota}</Table.Td>
                    <Table.Td>{p.turma}</Table.Td>
                    <Table.Td>{p.professor?.nome}</Table.Td>
                    <Table.Td>{p.dataAplicacao || '—'}</Table.Td>
                    <Table.Td>
                      <Button size="compact-xs" variant="subtle" onClick={() => setCalendario(p.id)}>
                        Calendário
                      </Button>
                    </Table.Td>
                  </Table.Tr>
                ))}
              </Table.Tbody>
            </Table>
          </Table.ScrollContainer>
        </Tabs.Panel>

        <Tabs.Panel value="cadastro" pt="md">
          {cadastro && (
            <SimpleGrid cols={{ base: 1, xs: 2 }} spacing="xs">
              {CAMPOS.map(([rotulo, chave]) => (
                <Paper key={chave} withBorder p="xs">
                  <Text size="xs" c="dimmed">
                    {rotulo}
                  </Text>
                  <Text size="sm">{cadastro[chave] ?? '—'}</Text>
                </Paper>
              ))}
            </SimpleGrid>
          )}
        </Tabs.Panel>
      </Tabs>
      <CalendarioModal provaId={calendario} onClose={() => setCalendario(null)} />
    </Stack>
  );
}
