package com.stockastic.marketdata.provider;

import com.stockastic.marketdata.constants.ProviderListingErrorMessages;
import com.stockastic.marketdata.exception.InvalidSymbolException;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Translates the public listing-code boundary into the private provider code.
 * The private prefix is deliberately never accepted as a public route value.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public record ProviderListingCode(String publicCode, String exchange, String providerInstrumentCode) {
    private static final int MAX_PUBLIC_CODE_LENGTH = 128;
    private static final Pattern NSE_PATTERN = Pattern.compile("[A-Z0-9&-]+\\.NS");
    private static final Pattern BSE_PATTERN = Pattern.compile("[A-Z0-9&-]+\\.BO");
    private static final String NSE = "NSE";
    private static final String BSE = "BSE";
    private static final String PROVIDER_PREFIX = "YAHOO:";

    /**
     * Translates a public listing code into a ProviderListingCode instance.
     * @param candidate the public listing code to translate
     * @return a ProviderListingCode instance corresponding to the public listing code
     */
    public static ProviderListingCode fromPublicCode(String candidate) {
        if (candidate == null) {
            throw new InvalidSymbolException();
        }

        String normalized = candidate.trim().toUpperCase(Locale.ROOT);
        // Ensure the normalized code is not empty and does not exceed the maximum length.
        if (normalized.isEmpty() || normalized.length() > MAX_PUBLIC_CODE_LENGTH) {
            throw new InvalidSymbolException();
        }
        // Determine the exchange and construct the provider instrument code based on the normalized public code.
        if (NSE_PATTERN.matcher(normalized).matches()) {
            return new ProviderListingCode(normalized, NSE, PROVIDER_PREFIX + NSE + ":" + normalized);
        }
        if (BSE_PATTERN.matcher(normalized).matches()) {
            return new ProviderListingCode(normalized, BSE, PROVIDER_PREFIX + BSE + ":" + normalized);
        }
        throw new InvalidSymbolException();
    }

    /**
     * Translates a provider instrument code into a ProviderListingCode instance.
     * @param providerInstrumentCode the provider instrument code to translate
     * @return a ProviderListingCode instance corresponding to the provider instrument code
     */
    public static ProviderListingCode fromProviderInstrumentCode(String providerInstrumentCode) {
        // Ensure the provider instrument code is not null and starts with the expected prefix.
        if (providerInstrumentCode == null || !providerInstrumentCode.startsWith(PROVIDER_PREFIX)) {
            throw new IllegalArgumentException(ProviderListingErrorMessages.INVALID_PROVIDER_INSTRUMENT_CODE);
        }

        String[] parts = providerInstrumentCode.split(":", 3);
        // Ensure the provider instrument code has the expected number of parts and the correct prefix.
        if (parts.length != 3 || !PROVIDER_PREFIX.substring(0, PROVIDER_PREFIX.length() - 1).equals(parts[0])) {
            throw new IllegalArgumentException(ProviderListingErrorMessages.INVALID_PROVIDER_INSTRUMENT_CODE);
        }

        ProviderListingCode listingCode = fromPublicCode(parts[2]);
        
        if (!listingCode.exchange.equals(parts[1])
                || !listingCode.providerInstrumentCode.equals(providerInstrumentCode)) {
            throw new IllegalArgumentException(ProviderListingErrorMessages.INVALID_PROVIDER_INSTRUMENT_CODE);
        }
        return listingCode;
    }
}

