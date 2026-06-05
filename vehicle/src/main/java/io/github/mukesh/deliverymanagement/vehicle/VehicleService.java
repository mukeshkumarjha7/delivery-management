package io.github.mukesh.deliverymanagement.vehicle;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class VehicleService {

    @Autowired
    private VehiclePersistence vehiclePersistence;

    @Transactional(readOnly = true)
    public Page<Vehicle> findAll(Pageable pageable) {
        return vehiclePersistence.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Vehicle findById(Long id) {
        return vehiclePersistence.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle", id));
    }

    @Transactional
    public Vehicle create(Vehicle vehicle) {
        if (vehiclePersistence.existsByPlateNumber(vehicle.getPlateNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Vehicle with plate number " + vehicle.getPlateNumber() + " already exists");
        }
        return vehiclePersistence.save(vehicle);
    }

    @Transactional
    public Vehicle update(Long id, Vehicle updated) {
        Vehicle existing = findById(id);
        existing.update(updated.getModel(), updated.getCapacity(), updated.getStatus());
        return vehiclePersistence.save(existing);
    }
}
