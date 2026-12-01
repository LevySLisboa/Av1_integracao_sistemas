import { Paper, SimpleGrid, Text } from '@mantine/core';
import { deApi } from '../utils/datas.js';

/** Média das notas e próxima prova a partir da lista de provas. */
export function resumir(provas) {
  const notas = provas.filter((p) => p.nota != null).map((p) => Number(p.nota));
  const media = notas.length ? notas.reduce((a, b) => a + b, 0) / notas.length : null;
  const hoje = new Date().toLocaleDateString('en-CA'); // yyyy-mm-dd local
  const futuras = provas
    .filter((p) => p.dataAplicacao && deApi(p.dataAplicacao) >= hoje)
    .sort((a, b) => deApi(a.dataAplicacao).localeCompare(deApi(b.dataAplicacao)));
  return { media, proxima: futuras[0] || null };
}

export default function Resumo({ itens }) {
  return (
    <SimpleGrid cols={{ base: 1, xs: itens.length }} spacing="sm">
      {itens.map(([rotulo, valor, detalhe]) => (
        <Paper key={rotulo} withBorder p="sm">
          <Text size="xs" c="dimmed">
            {rotulo}
          </Text>
          <Text fw={700} fz={26} lh={1.2}>
            {valor}
          </Text>
          {detalhe && (
            <Text size="xs" c="dimmed">
              {detalhe}
            </Text>
          )}
        </Paper>
      ))}
    </SimpleGrid>
  );
}
