package lk.global.supplychain.ejb;

import jakarta.ejb.Stateless;

@Stateless
public class MockCarrierGateway implements CarrierGatewayService {

    @Override
    public String trackShipment(String shipmentRef) {
        return "Simulated tracking: " + shipmentRef + " last scanned at regional hub, ETA within SLA window";
    }
}