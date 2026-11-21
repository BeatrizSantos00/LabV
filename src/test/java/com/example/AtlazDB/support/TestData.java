package com.example.AtlazDB.support;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import com.example.AtlazDB.enums.CnhType;
import com.example.AtlazDB.enums.FuelType;
import com.example.AtlazDB.enums.OccurrenceType;
import com.example.AtlazDB.enums.Profile;
import com.example.AtlazDB.enums.UserStatus;
import com.example.AtlazDB.enums.VehicleStatus;
import com.example.AtlazDB.enums.VehicleType;
import com.example.AtlazDB.model.City;
import com.example.AtlazDB.model.Model;
import com.example.AtlazDB.model.Refueling;
import com.example.AtlazDB.model.ServiceOrder;
import com.example.AtlazDB.model.User;
import com.example.AtlazDB.model.Vehicle;

/**
 * Factory of entities used by the unit tests.
 */
public final class TestData {

    private TestData() {
    }

    public static Model model(Long id) {
        Model model = new Model();
        model.setId(id);
        model.setModelName("Prisma");
        model.setBrandName("Chevrolet");
        return model;
    }

    public static City city(Long id) {
        City city = new City();
        city.setId(id);
        city.setName("São José dos Campos");
        city.setUf("SP");
        return city;
    }

    public static Vehicle vehicle(Long id, String prefix, VehicleStatus status, CnhType requiredCnh) {
        Vehicle vehicle = new Vehicle();
        vehicle.setId(id);
        vehicle.setPrefix(prefix);
        vehicle.setType(VehicleType.UTILITARIO);
        vehicle.setVehicleStatus(status);
        vehicle.setModel(model(1L));
        vehicle.setFuelType(FuelType.GASOLINA);
        vehicle.setKm(100.0);
        vehicle.setTipoCnhNecessaria(requiredCnh);
        vehicle.setKmTrocaOleo(new BigDecimal("10000"));
        return vehicle;
    }

    public static User user(Long id, UserStatus status, CnhType... cnhTypes) {
        User user = new User();
        user.setId(id);
        user.setName("Test User");
        user.setRegistration("000001");
        user.setEmail("test@email.com");
        user.setPasswordHash("hash-value");
        user.setProfile(Profile.TECNICO);
        user.setUserStatus(status);
        user.setCnhTypes(new HashSet<>(Arrays.asList(cnhTypes)));
        return user;
    }

    public static ServiceOrder order(Long id, Vehicle vehicle, User user, BigDecimal departureKm, BigDecimal arrivalKm) {
        ServiceOrder order = new ServiceOrder();
        order.setId(id);
        order.setServiceType(OccurrenceType.ADMINISTRATIVO);
        order.setDestinationLocation("Taubaté");
        order.setRequester("Requester");
        order.setDepartureKm(departureKm);
        order.setArrivalKm(arrivalKm);
        order.setVehicle(vehicle);
        order.setUser(user);
        return order;
    }

    public static Refueling refueling(Long id, ServiceOrder order, BigDecimal liters) {
        Refueling refueling = new Refueling();
        refueling.setId(id);
        refueling.setServiceOrder(order);
        refueling.setLiters(liters);
        refueling.setTotalValue(new BigDecimal("50"));
        refueling.setReceiptNumber("NF-" + id);
        return refueling;
    }

    public static Set<CnhType> cnh(CnhType... types) {
        return new HashSet<>(Arrays.asList(types));
    }
}
