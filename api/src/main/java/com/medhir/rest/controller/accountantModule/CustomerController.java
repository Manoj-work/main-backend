package com.medhir.rest.controller.accountantModule;

import com.medhir.rest.dto.accountantModule.CustomerCreateDTO;
import com.medhir.rest.dto.accountantModule.CustomerResponse;
import com.medhir.rest.dto.accountantModule.CustomerUpdateDTO;
import com.medhir.rest.model.accountantModule.Customer;
import com.medhir.rest.service.accountantModule.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService service;

    @PostMapping
    public ResponseEntity<CustomerResponse> createCustomer(@Valid @RequestBody CustomerCreateDTO customerDTO) {
        Customer customer = service.createCustomerFromDTO(customerDTO);
        return ResponseEntity.ok(service.mapToResponse(customer));
    }

    @GetMapping
    public ResponseEntity<List<CustomerResponse>> getAllCustomers() {
        List<Customer> customers = service.getAllCustomers();
        List<CustomerResponse> responses = customers.stream()
                .map(service::mapToResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{customerId}")
    public ResponseEntity<CustomerResponse> getCustomerById(@PathVariable String customerId) {
        Customer customer = service.getCustomerById(customerId);
        return ResponseEntity.ok(service.mapToResponse(customer));
    }

    @PutMapping("/{customerId}")
    public ResponseEntity<CustomerResponse> updateCustomer(@PathVariable String customerId, 
                                                        @Valid @RequestBody CustomerUpdateDTO customerUpdateDTO) {
        Customer updatedCustomer = service.updateCustomer(customerId, customerUpdateDTO);
        return ResponseEntity.ok(service.mapToResponse(updatedCustomer));
    }

    // New endpoint to get customers by Lead ID
    @GetMapping("/lead/{leadId}")
    public ResponseEntity<List<CustomerResponse>> getCustomersByLeadId(@PathVariable String leadId) {
        List<Customer> customers = service.getCustomersByLeadId(leadId);
        List<CustomerResponse> responses = customers.stream()
                .map(service::mapToResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    // New endpoint to search customers by name
    @GetMapping("/search/name")
    public ResponseEntity<List<CustomerResponse>> searchCustomersByName(@RequestParam String customerName) {
        List<Customer> customers = service.searchCustomersByName(customerName);
        List<CustomerResponse> responses = customers.stream()
                .map(service::mapToResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    // New endpoint to search customers by email
    @GetMapping("/search/email")
    public ResponseEntity<List<CustomerResponse>> searchCustomersByEmail(@RequestParam String email) {
        List<Customer> customers = service.searchCustomersByEmail(email);
        List<CustomerResponse> responses = customers.stream()
                .map(service::mapToResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    // New endpoint to get customer by email
    @GetMapping("/email/{email}")
    public ResponseEntity<CustomerResponse> getCustomerByEmail(@PathVariable String email) {
        Customer customer = service.getCustomerByEmail(email);
        return ResponseEntity.ok(service.mapToResponse(customer));
    }

    // New endpoint to check if customer exists by email
    @GetMapping("/exists/email/{email}")
    public ResponseEntity<Boolean> customerExistsByEmail(@PathVariable String email) {
        boolean exists = service.customerExistsByEmail(email);
        return ResponseEntity.ok(exists);
    }

}

