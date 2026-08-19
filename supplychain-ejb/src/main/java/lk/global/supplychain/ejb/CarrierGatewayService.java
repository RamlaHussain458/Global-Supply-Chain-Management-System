package lk.global.supplychain.ejb;

import jakarta.ejb.Local;

@Local
public interface CarrierGatewayService {
    String trackShipment(String shipmentRef);
}