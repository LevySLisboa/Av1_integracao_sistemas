import { useEffect, useState } from 'react';
import { Badge, Button, Center, Group, Loader, Select, Table, Text, TextInput } from '@mantine/core';
import { api } from '../../api.js';
import ErroAlert from '../ErroAlert.jsx';

const COR = {
  PROVA_CRIADA: 'blue', PROVA_ATUALIZADA: 'cyan', PROVA_EXCLUIDA: 'gray',
  LOGIN_SUCESSO: 'green', LOGIN_FALHA: 'orange', CONTA_BLOQUEADA: 'red', SENHA_ALTERADA: 'grape',
};

/** Trilha de auditoria: eventos publicados no Kafka e guardados pelo consumidor "auditoria". */
export default function Auditoria() {
  const [eventos, setEventos] = useState(null);
  const [erro, setErro] = useState(null);
  const [busca, setBusca] = useState('');
  const [tipo, setTipo] = useState(null);

  const [tipos, setTipos] = useState(() => Object.keys(COR).sort());
  const [atualizacao, setAtualizacao] = useState(0);

  useEffect(() => {
    let ativo = true;
    const params = new URLSearchParams({ limite: '200' });
    if (tipo) params.set('tipo', tipo);

    setEventos(null);
    setErro(null);
    api.listar(`/auditoria?${params}`).then((dados) => {
      if (!ativo) return;
      setEventos(dados);
      setTipos((anteriores) => [...new Set([...anteriores, ...dados.map((evento) => evento.tipo)])].sort());
    }).catch((e) => {
      if (ativo) setErro(e);
    });

    return () => {
      ativo = false;
    };
  }, [tipo, atualizacao]);
  const termo = busca.trim().toLowerCase();
  const visiveis = (eventos || []).filter(
    (e) => !termo || `${e.ator} ${e.resumo}`.toLowerCase().includes(termo),
  );

  return (
    <>
      <Group justify="space-between" mb="sm" wrap="wrap">
        <Group gap="xs">
          <TextInput size="xs" placeholder="Buscar..." aria-label="Buscar" value={busca} onChange={(e) => setBusca(e.currentTarget.value)} w={200} />
          <Select size="xs" placeholder="Todos os tipos" aria-label="Tipo" data={tipos} value={tipo} onChange={setTipo} clearable w={190} />
        </Group>
        <Group gap="xs">
          {eventos && (
            <Text size="sm" c="dimmed">
              {visiveis.length} de {eventos.length} evento(s)
            </Text>
          )}
          <Button size="compact-xs" variant="light" onClick={() => setAtualizacao((valor) => valor + 1)}>
            Atualizar
          </Button>
        </Group>
      </Group>
      {erro && <ErroAlert erro={erro} />}
      {!erro && !eventos && (
        <Center py="xl">
          <Loader size="sm" />
        </Center>
      )}
      {eventos && (
        <Table.ScrollContainer minWidth={640}>
          <Table striped highlightOnHover verticalSpacing="xs" fz="sm">
            <Table.Thead>
              <Table.Tr>
                <Table.Th>Quando</Table.Th>
                <Table.Th>Tipo</Table.Th>
                <Table.Th>Ator</Table.Th>
                <Table.Th>Resumo</Table.Th>
              </Table.Tr>
            </Table.Thead>
            <Table.Tbody>
              {visiveis.length === 0 && (
                <Table.Tr>
                  <Table.Td colSpan={4}>
                    <Text size="sm" c="dimmed" ta="center">
                      Nenhum evento.
                    </Text>
                  </Table.Td>
                </Table.Tr>
              )}
              {visiveis.map((e) => (
                <Table.Tr key={e.id}>
                  <Table.Td style={{ whiteSpace: 'nowrap' }}>
                    {new Date(e.ocorridoEm).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'medium' })}
                  </Table.Td>
                  <Table.Td>
                    <Badge color={COR[e.tipo] || 'gray'} variant="light" size="sm">
                      {e.tipo}
                    </Badge>
                  </Table.Td>
                  <Table.Td>{e.ator}</Table.Td>
                  <Table.Td>{e.resumo}</Table.Td>
                </Table.Tr>
              ))}
            </Table.Tbody>
          </Table>
        </Table.ScrollContainer>
      )}
    </>
  );
}
