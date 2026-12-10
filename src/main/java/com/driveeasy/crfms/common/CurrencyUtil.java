package com.driveeasy.crfms.common;

import java.text.NumberFormat;
import java.util.Locale;

public final class CurrencyUtil {

    private CurrencyUtil() {
    }

    public static String formatPkr(double amount) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMaximumFractionDigits(0);
        nf.setMinimumFractionDigits(0);
        return "Rs. " + nf.format(Math.round(amount));
    }
}
