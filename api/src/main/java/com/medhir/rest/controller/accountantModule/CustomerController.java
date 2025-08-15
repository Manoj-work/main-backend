//package com.medhir.rest.controller.accountantModule;
//
//import com.medhir.rest.dto.accountantModule.CustomerCreateDTO;
//import com.medhir.rest.dto.accountantModule.CustomerResponse;
//import com.medhir.rest.dto.accountantModule.CustomerUpdateDTO;
//import com.medhir.rest.model.accountantModule.Customer;
//import com.medhir.rest.service.accountantModule.CustomerService;
//import jakarta.validation.Valid;
//import lombok.RequiredArgsConstructor;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//
//import java.util.List;
//import java.util.stream.Collectors;
//
//@RestController
//@RequestMapping("/customers")
//@RequiredArgsConstructor
//public class CustomerController {
//
//    private final CustomerService service;
//
//    @PostMapping
//    public ResponseEntity<CustomerResponse> createCustomer(@Valid @RequestBody CustomerCreateDTO customerDTO) {
//        Customer customer = service.createCustomerFromDTO(customerDTO);
//        return ResponseEntity.ok(service.mapToResponse(customer));
//    }
//
//    @GetMapping
//    public ResponseEntity<List<CustomerResponse>> getAllCustomers() {
//        List<Customer> customers = service.getAllCustomers();
//        List<CustomerResponse> responses = customers.stream()
//                .map(service::mapToResponse)
//                .collect(Collectors.toList());
//        return ResponseEntity.ok(responses);
//    }
//
//    @GetMapping("/{customerId}")
//    public ResponseEntity<CustomerResponse> getCustomerById(@PathVariable String customerId) {
//        Customer customer = service.getCustomerById(customerId);
//        return ResponseEntity.ok(service.mapToResponse(customer));
//    }
//
//    @PutMapping("/{customerId}")
//    public ResponseEntity<CustomerResponse> updateCustomer(@PathVariable String customerId,
//                                                        @Valid @RequestBody CustomerUpdateDTO customerUpdateDTO) {
//        Customer updatedCustomer = service.updateCustomer(customerId, customerUpdateDTO);
//        return ResponseEntity.ok(service.mapToResponse(updatedCustomer));
//    }
//
//    // New endpoint to get customers by Lead ID
//    @GetMapping("/lead/{leadId}")
//    public ResponseEntity<List<CustomerResponse>> getCustomersByLeadId(@PathVariable String leadId) {
//        List<Customer> customers = service.getCustomersByLeadId(leadId);
//        List<CustomerResponse> responses = customers.stream()
//                .map(service::mapToResponse)
//                .collect(Collectors.toList());
//        return ResponseEntity.ok(responses);
//    }
//
//
//    @GetMapping("/email/{email}")
//    public ResponseEntity<CustomerResponse> getCustomerByEmail(@PathVariable String email) {
//        Customer customer = service.getCustomerByEmail(email);
//        return ResponseEntity.ok(service.mapToResponse(customer));
//    }
//
//}
//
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
    public ResponseEntity<CustomerResponse> createCustomer(
            @RequestParam String companyId,
            @Valid @RequestBody CustomerCreateDTO customerDTO) {
        Customer customer = service.createCustomerFromDTO(customerDTO,companyId);
        return ResponseEntity.ok(service.mapToResponse(customer));
    }

    @GetMapping
    public ResponseEntity<List<CustomerResponse>> getAllCustomers(@RequestParam String companyId) {
        List<Customer> customers = service.getAllCustomers(companyId);
        List<CustomerResponse> responses = customers.stream()
                .map(service::mapToResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{customerId}")
    public ResponseEntity<CustomerResponse> getCustomerById(
            @RequestParam String companyId,
            @PathVariable String customerId) {
        Customer customer = service.getCustomerById(customerId, companyId);
        return ResponseEntity.ok(service.mapToResponse(customer));
    }

    @PutMapping("/{customerId}")
    public ResponseEntity<CustomerResponse> updateCustomer(
            @RequestParam String companyId,
            @PathVariable String customerId,
            @Valid @RequestBody CustomerUpdateDTO customerUpdateDTO) {
        Customer updatedCustomer = service.updateCustomer(customerId, customerUpdateDTO, companyId);
        return ResponseEntity.ok(service.mapToResponse(updatedCustomer));
    }

    @GetMapping("/lead/{leadId}")
    public ResponseEntity<List<CustomerResponse>> getCustomersByLeadId(
            @RequestParam String companyId,
            @PathVariable String leadId) {
        List<Customer> customers = service.getCustomersByLeadId(leadId, companyId);
        List<CustomerResponse> responses = customers.stream()
                .map(service::mapToResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }


}
