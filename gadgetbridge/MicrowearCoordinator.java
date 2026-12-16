package nodomain.freeyourgadget.gadgetbridge.devices.microwear;

import androidx.annotation.NonNull;

import java.util.regex.Pattern;

import nodomain.freeyourgadget.gadgetbridge.R;
import nodomain.freeyourgadget.gadgetbridge.devices.AbstractBLEDeviceCoordinator;
import nodomain.freeyourgadget.gadgetbridge.impl.GBDevice;
import nodomain.freeyourgadget.gadgetbridge.service.DeviceSupport;
import nodomain.freeyourgadget.gadgetbridge.service.devices.microwear.MicrowearDeviceSupport;

/**
 * Microwear "Watch Ultra" (firmware NJ-R5K-1.0.2). Suporte basico e EXPERIMENTAL:
 * conexao, hora, firmware e bateria. Ver PROTOCOLO.md.
 *
 * NAO COMPILADO contra o codigo atual do Gadgetbridge (o repositorio nao estava acessivel
 * ao autor). Se alguma assinatura divergir, ajuste conforme o tutorial:
 * https://gadgetbridge.org/internals/development/new-gadget
 */
public class MicrowearCoordinator extends AbstractBLEDeviceCoordinator {

    @Override
    public String getManufacturer() {
        return "Microwear";
    }

    @Override
    public int getDeviceNameResource() {
        return R.string.devicetype_microwear_watch_ultra;
    }

    @NonNull
    @Override
    public DeviceSupport createDeviceSupport(@NonNull final GBDevice device) {
        return new MicrowearDeviceSupport();
    }

    /** Correspondencia exata (full match) com o nome anunciado: "Watch Ultra". */
    @Override
    protected Pattern getSupportedDeviceName() {
        return Pattern.compile("Watch Ultra");
    }

    @Override
    public int getBondingStyle() {
        return BONDING_STYLE_ASK;
    }

    // Nada alem do basico esta implementado: manter tudo como false evita telas que nao funcionam.
    @Override
    public boolean supportsActivityDataFetching() {
        return false;
    }

    @Override
    public boolean supportsFindDevice() {
        return false;
    }
}
