import { useCallback, useEffect, useMemo, useState } from 'react';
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

  const carregar = useCallback(async () => {
    try {
      setEventos(await api.listar('/auditoria?limite=200'));
      setErro(null);
    } catch (e) {
      setErro(e);
    }
  }, []);

  useEffect(() => {
    carregar();
  }, [carregar]);

  const tipos = useMemo(() => [...new Set((eventos || []).map((e) => e.tipo))].sort(), [eventos]);
  const termo = busca.trim().toLowerCase();
  const visiveis = (eventos || []).filter(
    (e) => (!tipo || e.tipo === tipo) && (!termo || `${e.ator} ${e.resumo}`.toLowerCase().includes(termo)),
  );

  if (erro) return <ErroAlert erro={erro} />;
  if (!eventos) {
    return (
      <Center py="xl">
        <Loader size="sm" />
      </Center>
    );
  }

  return (
    <>
      <Group justify="space-between" mb="sm" wrap="wrap">
        <Group gap="xs">
          <TextInput size="xs" placeholder="Buscar..." aria-label="Buscar" value={busca} onChange={(e) => setBusca(e.currentTarget.value)} w={200} />
          <Select size="xs" placeholder="Todos os tipos" aria-label="Tipo" data={tipos} value={tipo} onChange={setTipo} clearable w={190} />
        </Group>
        <Group gap="xs">
          <Text size="sm" c="dimmed">
            {visiveis.length} de {eventos.length} evento(s)
          </Text>
          <Button size="compact-xs" variant="light" onClick={carregar}>
            Atualizar
          </Button>
        </Group>
      </Group>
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
    </>
  );
}
