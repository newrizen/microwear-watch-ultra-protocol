# Capturas HCI: como fazer e como compartilhar sem estragar nem expor dados

## Fazer a captura (Android)
1. Opções do desenvolvedor → ativar **Registro de rastreamento HCI do Bluetooth** (modo completo). Desligar e ligar o Bluetooth.
2. Usar o app original seguindo um **roteiro** e anotando a hora de cada ação.
3. Obter o arquivo: gerar o relatório de erros completo (a notificação "Relatório de erros capturado" abre o compartilhamento) e procurar `btsnoop_hci.log` dentro do `.zip` (normalmente em `FS/data/misc/bluetooth/logs/`). O `btsnoop_hci.log.last` é o log **anterior** (o Android alterna entre os dois); ele pode ter a conexão inicial e eventos mais antigos.

## Compartilhar
- **Compacte em `.zip` antes de enviar.** Se o arquivo for colado ou anexado como texto, os bytes viram `\XX` e parte se perde (foi o que aconteceu nas capturas A e B). `tools/recuperar_log_texto.py` reconstrói quase tudo, mas é melhor não precisar.
- **Nunca publique o log bruto** em issue ou repositório: ele contém dados de saúde, notificações recebidas, nome de contatos/apps e endereços Bluetooth. Compartilhe só trechos decodificados e revisados (`btsnoop_decode.py --csv`, removendo linhas com MAC, nomes ou textos de mensagens).

## O que cada captura já cobre
| Captura | Duração | Conteúdo útil |
|---|---|---|
| A | ~19 min | Conexão e inicialização completas, ajuste de hora, consultas iniciais, envio de 8 watchfaces |
| B | ~11 min | Bateria ao longo do tempo, passos ao vivo, 3 sincronizações, janela horária (`0x54`), fluxo de sensor `0x7E` |
