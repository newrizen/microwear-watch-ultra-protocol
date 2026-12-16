# Driver básico do Watch Ultra no Gadgetbridge — como aplicar

**Estado:** experimental. A lógica do protocolo foi testada (testes unitários com quadros reais da captura), mas as duas classes Android **não foram compiladas** contra o Gadgetbridge (o repositório estava inacessível para mim). Trechos que podem divergir da sua versão estão marcados com `VERIFICAR`. O suporte cobre: conexão, ajuste de hora, firmware e bateria **(provável)**.

## Arquivos e destino (dentro de `app/src/main/java/nodomain/freeyourgadget/gadgetbridge/`)
| Arquivo | Destino |
|---|---|
| `MicrowearFrame.java` | `devices/microwear/` |
| `MicrowearFrameParser.java` | `devices/microwear/` |
| `MicrowearActivity.java` | `devices/microwear/` |
| `MicrowearCoordinator.java` | `devices/microwear/` |
| `MicrowearDeviceSupport.java` | `service/devices/microwear/` |

## Duas edições em arquivos existentes
1. `model/DeviceType.java` — adicione uma constante (mesmo padrão das vizinhas) e o import:
   ```java
   MICROWEAR_WATCH_ULTRA(MicrowearCoordinator::new),
   import nodomain.freeyourgadget.gadgetbridge.devices.microwear.MicrowearCoordinator;
   ```
2. `app/src/main/res/values/strings.xml`:
   ```xml
   <string name="devicetype_microwear_watch_ultra">Microwear Watch Ultra</string>
   ```
(Os testes ficam em `tests/`; são só para rodar com `javac`, fora do app.)

## Compilar
```
git clone https://codeberg.org/Freeyourgadget/Gadgetbridge.git
# copie os arquivos, faça as 2 edições, depois:
./gradlew assembleDebug
```
Se o compilador reclamar, o tutorial oficial mostra a assinatura atual de cada método: https://gadgetbridge.org/internals/development/new-gadget
Pontos mais prováveis: `createDeviceSupport` vs `getDeviceSupportClass`, o 3º parâmetro de `onCharacteristicChanged`, o pacote de `GBDeviceEventBatteryInfo`, o enum `GBDevice.State`.

## Testar no celular
1. Force a parada do MActivePro e desconecte o relógio dele.
2. No Gadgetbridge: Adicionar dispositivo → "Watch Ultra" deve aparecer com o nome do tipo (não mais "UNKNOWN") → parear.
3. Confira: firmware "NJ-R5K-1.0.2" na tela do dispositivo, hora do relógio acertada e bateria. **Compare a bateria com a tela do relógio**; se não bater, abra uma issue com os dois valores. Os passos aparecem no log (`Atividade 0x51: passos=…`).
4. Se algo falhar, ative o log (Configurações → Gravar logs) e me envie o arquivo.

## Rodar os testes de protocolo (sem Android)
```
mkdir -p t/nodomain/freeyourgadget/gadgetbridge/devices/microwear
cp gadgetbridge/MicrowearFrame.java gadgetbridge/MicrowearFrameParser.java gadgetbridge/MicrowearActivity.java t/nodomain/freeyourgadget/gadgetbridge/devices/microwear/
javac -d out t/nodomain/freeyourgadget/gadgetbridge/devices/microwear/*.java tests/MicrowearFrameTest.java tests/MicrowearFrameParserTest.java tests/MicrowearActivityTest.java
java -cp out MicrowearFrameTest && java -cp out MicrowearFrameParserTest && java -cp out MicrowearActivityTest
```
