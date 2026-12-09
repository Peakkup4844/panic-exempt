package com.figurapanicexempt;

import com.figurapanicexempt.network.ExemptNetwork;
import net.minecraftforge.fml.common.Mod;

@Mod(FiguraPanicExempt.MOD_ID)
public class FiguraPanicExempt {
    public static final String MOD_ID = "figurapanicexempt";

    public FiguraPanicExempt() {
        ExemptNetwork.register();
    }
}
