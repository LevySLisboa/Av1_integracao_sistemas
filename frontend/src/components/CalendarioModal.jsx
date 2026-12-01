import { useEffect, useState } from 'react';
import { Alert, Center, List, Loader, Modal, Stack, Text } from '@mantine/core';
import { api } from '../api.js';
import { paraApi } from '../utils/datas.js';
import ErroAlert from './ErroAlert.jsx';

const DIAS = {
  MONDAY: 'segunda-feira', TUESDAY: 'terça-feira', WEDNESDAY: 'quarta-feira', THURSDAY: 'quinta-feira',
  FRIDAY: 'sexta-feira', SATURDAY: 'sábado', SUNDAY: 'domingo',
};

/** Cruza a data da prova com os feriados nacionais (BrasilAPI), via GET /integracao/provas/{id}/calendario. */
export default function CalendarioModal({ provaId, onClose }) {
  const [dados, setDados] = useState(null);
  const [erro, setErro] = useState(null);
  const [carregando, setCarregando] = useState(false);

  useEffect(() => {
    if (provaId == null) return undefined;
    let ativo = true;
    setDados(null);
    setErro(null);
    setCarregando(true);
    api
      .listar(`/integracao/provas/${provaId}/calendario`)
      .then((d) => ativo && setDados(d))
      .catch((e) => ativo && setErro(e))
      .finally(() => ativo && setCarregando(false));
    return () => {
      ativo = false;
    };
  }, [provaId]);

  const local = dados?.dadosLocais;
  const externo = dados?.dadosExternos;

  return (
    <Modal opened={provaId != null} onClose={onClose} title="Calendário da prova" centered>
      {carregando && (
        <Center py="lg">
          <Loader size="sm" />
        </Center>
      )}
      <ErroAlert erro={erro} />
      {dados && (
        <Stack gap="sm">
          <Text size="sm">
            <b>{local.disciplina}</b> · {paraApi(local.dataAplicacao)} ({DIAS[local.diaDaSemana] || local.diaDaSemana})
          </Text>
          <Alert color={dados.alerta ? 'yellow' : 'green'} variant="light" title={dados.alerta ? 'Atenção' : 'Tudo certo'}>
            {dados.alerta || 'A data não coincide com feriado nacional nem com fim de semana.'}
          </Alert>
          {externo.proximosFeriados?.length > 0 && (
            <div>
              <Text size="sm" fw={600} mb={4}>
                Próximos feriados nacionais
              </Text>
              <List size="sm">
                {externo.proximosFeriados.map((f) => (
                  <List.Item key={f.date}>
                    {paraApi(f.date)}: {f.name}
                  </List.Item>
                ))}
              </List>
            </div>
          )}
          <Text size="xs" c="dimmed">
            Fonte: {externo.fonte}
          </Text>
        </Stack>
      )}
    </Modal>
  );
}
