package lk.global.supplychain.web;

import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lk.global.supplychain.ejb.ShipmentService;
import lk.global.supplychain.ejb.VendorService;
import lk.global.supplychain.entity.Shipment;
import lk.global.supplychain.entity.ShipmentStatus;
import lk.global.supplychain.entity.Vendor;

import java.io.IOException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@WebServlet("/test")
public class TestServlet extends HttpServlet {

    @EJB
    private ShipmentService shipmentService;

    @EJB
    private VendorService vendorService;

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            // 1. create a vendor to attach the shipment to
            Vendor vendor = new Vendor();
            vendor.setName("Test Vendor " + System.currentTimeMillis());
            vendor.setContactEmail("vendor@test.com");
            vendorService.registerVendor(vendor);

            // 2. create a shipment with the customs fields filled in
            Shipment shipment = new Shipment();
            shipment.setShipmentRef("SHIP-" + System.currentTimeMillis());
            shipment.setOrigin("Colombo");
            shipment.setDestination("Singapore");
            shipment.setCustomsDeadline(Instant.now().plus(5, ChronoUnit.DAYS));
            shipment.setHsCode("8471.30");
            shipment.setDeclaredValue(1000.0);
            shipment.setVendor(vendor);
            shipmentService.createShipment(shipment);

            // 3. this is the call that should trigger both interceptors
            shipmentService.updateStatus(shipment.getId(), ShipmentStatus.CUSTOMS_CLEARED, null);

            resp.getWriter().println("Test completed — shipment id: " + shipment.getId());

        } catch (Exception e) {
            e.printStackTrace(resp.getWriter());
        }
    }
}