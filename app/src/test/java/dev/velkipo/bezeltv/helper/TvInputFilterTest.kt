package dev.velkipo.bezeltv.helper

import android.media.tv.TvInputInfo
import dev.velkipo.bezeltv.helper.data.system.TvInputFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TvInputFilterTest {

    @Test
    fun isPhysicalInputFiltersOutCecLogicalAndNonPhysicalTuners() {
        assertTrue(
            TvInputFilter.isPhysicalInput(
                isPassthrough = true,
                isTunerType = false,
                inputId = "com.vestel.tvinput/.HdmiInputService/HW5"
            )
        )
        assertTrue(
            TvInputFilter.isPhysicalInput(
                isPassthrough = false,
                isTunerType = true,
                isSystemService = true,
                hasLauncherActivity = false,
                inputId = "com.vestel.tvinput/.DtvInputService/HW16"
            )
        )
        assertFalse(
            TvInputFilter.isPhysicalInput(
                isPassthrough = true,
                isTunerType = false,
                inputId = "com.vestel.tvinput/.HdmiInputService/HDMI2000",
                parentId = "com.vestel.tvinput/.HdmiInputService/HW5"
            )
        )
        assertFalse(
            TvInputFilter.isPhysicalInput(
                isPassthrough = true,
                isTunerType = false,
                inputId = "com.vestel.tvinput/.HdmiInputService/HDMI4000",
                parentId = null
            )
        )
        assertFalse(
            TvInputFilter.isPhysicalInput(
                isPassthrough = false,
                isTunerType = true,
                isSystemService = false,
                hasLauncherActivity = true,
                inputId = "com.streaming.app/.ChannelsService/1"
            )
        )
    }

    @Test
    fun normalizeHardwareLabelTranslatesTunersAndAnalogPorts() {
        assertEquals(
            "TV analógica",
            TvInputFilter.normalizeHardwareLabel(
                rawLabel = "Tuner(ATV)",
                androidType = TvInputInfo.TYPE_TUNER,
                tunerLabel = "TV en directo",
                compositeLabel = "AV / Vídeo compuesto",
                componentLabel = "Componentes (YPbPr)",
                scartLabel = "Euroconector (SCART)",
                fallbackId = "id",
                analogTunerLabel = "TV analógica",
                digitalTunerLabel = "TV digital (TDT)"
            )
        )
        assertEquals(
            "TV digital (TDT)",
            TvInputFilter.normalizeHardwareLabel(
                rawLabel = "Tuner ( DTV )",
                androidType = TvInputInfo.TYPE_TUNER,
                tunerLabel = "TV en directo",
                compositeLabel = "AV / Vídeo compuesto",
                componentLabel = "Componentes (YPbPr)",
                scartLabel = "Euroconector (SCART)",
                fallbackId = "id",
                analogTunerLabel = "TV analógica",
                digitalTunerLabel = "TV digital (TDT)"
            )
        )
        assertEquals(
            "TV por cable",
            TvInputFilter.normalizeHardwareLabel(
                rawLabel = "DVB-C",
                androidType = TvInputInfo.TYPE_TUNER,
                tunerLabel = "Antena / TV",
                compositeLabel = "AV / Vídeo compuesto",
                componentLabel = "Componentes (YPbPr)",
                scartLabel = "Euroconector (SCART)",
                fallbackId = "id",
                cableTunerLabel = "TV por cable",
                satelliteTunerLabel = "TV por satélite"
            )
        )
        assertEquals(
            "TV por satélite",
            TvInputFilter.normalizeHardwareLabel(
                rawLabel = "Satellite",
                androidType = TvInputInfo.TYPE_TUNER,
                tunerLabel = "Antena / TV",
                compositeLabel = "AV / Vídeo compuesto",
                componentLabel = "Componentes (YPbPr)",
                scartLabel = "Euroconector (SCART)",
                fallbackId = "id",
                cableTunerLabel = "TV por cable",
                satelliteTunerLabel = "TV por satélite"
            )
        )
        assertEquals(
            "AV / Vídeo compuesto 2",
            TvInputFilter.normalizeHardwareLabel(
                rawLabel = "AV2",
                androidType = TvInputInfo.TYPE_COMPOSITE,
                tunerLabel = "Antena / TV",
                compositeLabel = "AV / Vídeo compuesto",
                componentLabel = "Componentes (YPbPr)",
                scartLabel = "Euroconector (SCART)",
                fallbackId = "id"
            )
        )
        assertEquals(
            "HDMI 2 · Consola",
            TvInputFilter.normalizeHardwareLabel(
                rawLabel = "  HDMI 2 · Consola ",
                androidType = TvInputInfo.TYPE_HDMI,
                tunerLabel = "Antena / TV",
                compositeLabel = "AV / Vídeo compuesto",
                componentLabel = "Componentes (YPbPr)",
                scartLabel = "Euroconector (SCART)",
                fallbackId = "id"
            )
        )
    }
}
