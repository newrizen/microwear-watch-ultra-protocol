package nodomain.freeyourgadget.gadgetbridge.service.devices.microwear;

import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCharacteristic;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.TimeZone;
import java.util.UUID;

import nodomain.freeyourgadget.gadgetbridge.deviceevents.GBDeviceEventBatteryInfo;
import nodomain.freeyourgadget.gadgetbridge.devices.microwear.MicrowearActivity;
import nodomain.freeyourgadget.gadgetbridge.devices.microwear.MicrowearFrame;
import nodomain.freeyourgadget.gadgetbridge.devices.microwear.MicrowearFrameParser;
import nodomain.freeyourgadget.gadgetbridge.model.BatteryState;
import nodomain.freeyourgadget.gadgetbridge.service.btle.AbstractBTLESingleDeviceSupport;
import nodomain.freeyourgadget.gadgetbridge.service.btle.TransactionBuilder;

/**
 * Suporte basico ao Microwear Watch Ultra: hora, firmware, bateria.
 * Protocolo deduzido de captura HCI (ver PROTOCOLO.md).
 *
 * NAO COMPILADO contra o Gadgetbridge atual: marcado com "VERIFICAR" onde a API pode diferir.
 */
public class MicrowearDeviceSupport extends AbstractBTLESingleDeviceSupport {
    private static final Logger LOG = LoggerFactory.getLogger(MicrowearDeviceSupport.class);

    public static final UUID UUID_SERVICE =
            UUID.fromString("000001ff-3c17-d293-8e48-14fe2e4da212");
    public static final UUID UUID_WRITE =
            UUID.fromString("0000ff02-0000-1000-8000-00805f9b34fb");
    public static final UUID UUID_NOTIFY =
            UUID.fromString("0000ff03-0000-1000-8000-00805f9b34fb");

    private final MicrowearFrameParser parser = new MicrowearFrameParser();

    public MicrowearDeviceSupport() {
        super(LOG);
        addSupportedService(UUID_SERVICE);
    }

    @Override
    protected TransactionBuilder initializeDevice(final TransactionBuilder builder) {
        LOG.info("Inicializando Watch Ultra");
        parser.reset();
        builder.setDeviceState(nodomain.freeyourgadget.gadgetbridge.impl.GBDevice.State.INITIALIZING); // VERIFICAR

        builder.notify(getCharacteristic(UUID_NOTIFY), true);

        // Mesmas consultas que o MActivePro faz ao conectar (somente leitura) + ajuste de hora.
        write(builder, MicrowearFrame.query(MicrowearFrame.CMD_FIRMWARE));
        write(builder, MicrowearFrame.query(MicrowearFrame.CMD_DEVICE_MODEL));
        write(builder, buildTimeFrame());
        write(builder, MicrowearFrame.query(MicrowearFrame.CMD_DEVICE_INFO));

        // Evita erro de banco de dados ate o firmware ser conhecido.
        getDevice().setFirmwareVersion("N/A");
        builder.setDeviceState(nodomain.freeyourgadget.gadgetbridge.impl.GBDevice.State.INITIALIZED); // VERIFICAR
        return builder;
    }

    @Override
    public boolean useAutoConnect() {
        return false;
    }

    @Override
    public void onSetTime() {
        try {
            final TransactionBuilder builder = performInitialized("set time");
            write(builder, buildTimeFrame());
            builder.queue();
        } catch (final Exception e) {
            LOG.error("Falha ao ajustar a hora", e);
        }
    }

    @Override
    public boolean onCharacteristicChanged(final BluetoothGatt gatt,
                                           final BluetoothGattCharacteristic characteristic,
                                           final byte[] value) { // VERIFICAR: versoes antigas nao tem o 3o parametro
        if (UUID_NOTIFY.equals(characteristic.getUuid())) {
            for (final MicrowearFrame f : parser.feed(value)) {
                handleFrame(f);
            }
            return true;
        }
        return super.onCharacteristicChanged(gatt, characteristic, value);
    }

    private void handleFrame(final MicrowearFrame f) {
        if (f.type != MicrowearFrame.TYPE_RESPONSE) {
            return;
        }
        switch (f.cmd) {
            case MicrowearFrame.CMD_FIRMWARE: {
                final String fw = new String(f.payload, StandardCharsets.US_ASCII).trim();
                LOG.info("Firmware: {}", fw);
                getDevice().setFirmwareVersion(fw);
                getDevice().sendDeviceUpdateIntent(getContext()); // VERIFICAR
                break;
            }
            case MicrowearFrame.CMD_STATUS: {
                // byte0 = bateria em % (consistente em 2 capturas: 86->85 descarregando, 79->80 carregando;
                // confira com a tela do relogio)
                if (f.payload.length > 0) {
                    final int level = f.payload[0] & 0xFF;
                    if (level <= 100) {
                        final GBDeviceEventBatteryInfo ev = new GBDeviceEventBatteryInfo();
                        ev.level = level;
                        ev.state = BatteryState.BATTERY_NORMAL;
                        evaluateGBDeviceEvent(ev); // VERIFICAR
                    }
                }
                break;
            }
            case MicrowearFrame.CMD_ACTIVITY_LIVE:
            case MicrowearFrame.CMD_DAY_SUMMARY_SHORT:
            case MicrowearFrame.CMD_DAY_SUMMARY_LONG: {
                // Ainda sem gravar no banco: so registra no log ate o significado dos campos ser confirmado.
                final MicrowearActivity act = MicrowearActivity.from(f);
                if (act != null) {
                    LOG.info("Atividade 0x{}: passos={} A={} B={} C={} meta={}",
                            Integer.toHexString(f.cmd), act.steps, act.metricA, act.metricB, act.metricC, act.stepGoal);
                }
                break;
            }
            default:
                LOG.debug("Comando 0x{} ignorado ({} bytes)", Integer.toHexString(f.cmd), f.payload.length);
        }
    }

    /**
     * O MActivePro envia a hora LOCAL (relogio de parede) como se fosse UTC, em segundos,
     * 4 bytes little-endian.
     */
    private static MicrowearFrame buildTimeFrame() {
        final long now = System.currentTimeMillis();
        final long localSeconds = (now + TimeZone.getDefault().getOffset(now)) / 1000L;
        return MicrowearFrame.setTime(localSeconds);
    }

    private void write(final TransactionBuilder builder, final MicrowearFrame frame) {
        final BluetoothGattCharacteristic c = getCharacteristic(UUID_WRITE);
        c.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE); // FF02 = writeNoResponse
        builder.write(c, frame.encode());
    }
}
