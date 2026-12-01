import { useCallback, useEffect, useState } from 'react';
import { ActionIcon, Button, Group, Indicator, Paper, Popover, ScrollArea, Stack, Text } from '@mantine/core';
import { api } from '../api.js';

const agora = (iso) => new Date(iso).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' });

/** Sininho com as notificações geradas pelos eventos (consumidor Kafka). Consulta a API a cada 20 s. */
export default function Notificacoes() {
  const [itens, setItens] = useState([]);
  const [aberto, setAberto] = useState(false);

  const carregar = useCallback(async () => {
    try {
      setItens(await api.listar('/notificacoes'));
    } catch {
      /* silencioso: a próxima consulta tenta de novo */
    }
  }, []);

  useEffect(() => {
    carregar();
    const timer = setInterval(carregar, 20000);
    return () => clearInterval(timer);
  }, [carregar]);

  const naoLidas = itens.filter((n) => !n.lida).length;

  async function ler(n) {
    if (n.lida) return;
    await api.criar(`/notificacoes/${n.id}/lida`);
    carregar();
  }

  async function lerTodas() {
    await api.criar('/notificacoes/lidas');
    carregar();
  }

  return (
    <Popover opened={aberto} onChange={setAberto} width={340} position="bottom-end" withArrow shadow="md">
      <Popover.Target>
        <Indicator label={naoLidas} disabled={naoLidas === 0} size={18} color="red" offset={4}>
          <ActionIcon variant="default" size="lg" aria-label="Notificações" onClick={() => setAberto((o) => !o)}>
            🔔
          </ActionIcon>
        </Indicator>
      </Popover.Target>
      <Popover.Dropdown>
        <Group justify="space-between" mb="xs">
          <Text fw={600} size="sm">
            Notificações
          </Text>
          <Button size="compact-xs" variant="subtle" disabled={naoLidas === 0} onClick={lerTodas}>
            Marcar todas como lidas
          </Button>
        </Group>
        <ScrollArea.Autosize mah={320}>
          <Stack gap="xs">
            {itens.length === 0 && (
              <Text size="sm" c="dimmed" ta="center" py="md">
                Nenhuma notificação.
              </Text>
            )}
            {itens.map((n) => (
              <Paper
                key={n.id}
                withBorder
                p="xs"
                onClick={() => ler(n)}
                style={{
                  cursor: n.lida ? 'default' : 'pointer',
                  borderLeft: n.lida ? undefined : '4px solid var(--mantine-color-tinta-6)',
                }}
              >
                <Text size="sm" fw={n.lida ? 400 : 600}>
                  {n.titulo}
                </Text>
                <Text size="xs">{n.mensagem}</Text>
                <Text size="xs" c="dimmed">
                  {agora(n.criadaEm)}
                </Text>
              </Paper>
            ))}
          </Stack>
        </ScrollArea.Autosize>
      </Popover.Dropdown>
    </Popover>
  );
}
