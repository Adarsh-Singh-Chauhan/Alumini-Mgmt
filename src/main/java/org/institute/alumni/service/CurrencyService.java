package org.institute.alumni.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.institute.alumni.config.AppProperties;
import org.springframework.stereotype.Service;

/** Approximate foreign-currency figures at fixed demo rates. Amounts are always recorded in rupees. */
@Service("currency")
public class CurrencyService {

    private static final Map<String, String> SYMBOLS = Map.of("USD", "US$", "GBP", "\u00A3", "SGD", "S$", "AED", "AED\u00A0");

    private final Map<String, BigDecimal> rates;

    public CurrencyService(AppProperties props) {
        this.rates = props.getGiving().getIndicativeRates();
    }

    public List<String> getCodes() {
        return rates.keySet().stream().toList();
    }

    public boolean supports(String code) {
        return code != null && rates.containsKey(code);
    }

    /** Foreign figures use Western grouping; rupee figures elsewhere use Indian grouping. */
    public String approx(long rupees, String code) {
        if (!supports(code)) {
            return "";
        }
        BigDecimal units = BigDecimal.valueOf(rupees).divide(rates.get(code), 0, RoundingMode.HALF_UP);
        return SYMBOLS.getOrDefault(code, code + " ") + NumberFormat.getIntegerInstance(Locale.US).format(units);
    }

    public String rateNote(String code) {
        if (!supports(code)) {
            return "";
        }
        return "\u20B9" + rates.get(code).stripTrailingZeros().toPlainString() + " to " + SYMBOLS.getOrDefault(code, code).trim() + "1";
    }
}
