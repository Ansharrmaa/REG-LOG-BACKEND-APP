package com.auth.reglog.service.payment;

import com.auth.reglog.dto.response.PaymentProviderInfoResponse;
import com.auth.reglog.entity.PaymentProvider;
import com.auth.reglog.exception.PaymentException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Resolves PaymentGateway implementations dynamically.
 */
@Component
public class PaymentGatewayFactory {

    private final Map<PaymentProvider, PaymentGateway> gatewayMap = new EnumMap<>(PaymentProvider.class);

    public PaymentGatewayFactory(List<PaymentGateway> gateways) {
        for (PaymentGateway gateway : gateways) {
            gatewayMap.put(gateway.getProvider(), gateway);
        }
    }

    public PaymentGateway getGateway(PaymentProvider provider) {
        PaymentGateway gateway = gatewayMap.get(provider);
        if (gateway == null || !gateway.isEnabled()) {
            throw new PaymentException(
                HttpStatus.BAD_REQUEST,
                "PROVIDER_UNAVAILABLE",
                "Payment provider " + provider + " is not available right now.",
                true,
                "SWITCH_PROVIDER"
            );
        }
        return gateway;
    }

    public List<PaymentProviderInfoResponse> listEnabledProviders() {
        return gatewayMap.values().stream()
                .filter(PaymentGateway::isEnabled)
                .map(PaymentGateway::getProviderInfo)
                .toList();
    }
}
