package com.medhir.rest.service.accountantModule;

import com.medhir.rest.dto.accountantModule.CustomerCreateDTO;
import com.medhir.rest.dto.accountantModule.CustomerResponse;
import com.medhir.rest.dto.accountantModule.CustomerUpdateDTO;
import com.medhir.rest.exception.DuplicateResourceException;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.model.accountantModule.Customer;
import com.medhir.rest.repository.accountantModule.CustomerRepository;
import com.medhir.rest.utils.SnowflakeIdGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;

    @Autowired
    private SnowflakeIdGenerator snowflakeIdGenerator;

    // ---------------------- CREATE ----------------------
    public Customer createCustomerFromDTO(String companyId, CustomerCreateDTO customerDTO) {
        if (customerRepository.existsByEmailAndCompanyId(customerDTO.getEmail(), companyId)) {
            throw new DuplicateResourceException(
                    "Customer with email " + customerDTO.getEmail() + " already exists in this company"
            );
        }
        if (customerRepository.existsByContactNumberAndCompanyId(customerDTO.getContactNumber(), companyId)) {
            throw new DuplicateResourceException(
                    "Customer with phone number " + customerDTO.getContactNumber() + " already exists in this company"
            );
        }

        Customer customer = Customer.builder()
                .customerId("CUS-" + snowflakeIdGenerator.nextId())
                .companyId(companyId)
                .customerName(customerDTO.getCustomerName())
                .companyName(customerDTO.getCompanyName())
                .email(customerDTO.getEmail())
                .contactNumber(customerDTO.getContactNumber())
                .address(customerDTO.getAddress())
                .gst(customerDTO.getGst())
                .leadId(customerDTO.getLeadId())
                .addressDetails(customerDTO.getAddressDetails() != null ?
                        Customer.AddressDetails.builder()
                                .address(customerDTO.getAddressDetails().getAddress())
                                .city(customerDTO.getAddressDetails().getCity())
                                .state(customerDTO.getAddressDetails().getState())
                                .build()
                        : null)
                .build();

        return customerRepository.save(customer);
    }

    // ---------------------- UPDATE ----------------------
    public Customer updateCustomer(String companyId, String customerId, CustomerUpdateDTO dto) {
        Customer existingCustomer = getCustomerById(companyId, customerId);

        if (!existingCustomer.getEmail().equals(dto.getEmail()) &&
                customerRepository.existsByEmailAndCompanyId(dto.getEmail(), companyId)) {
            throw new DuplicateResourceException("Customer with email already exists in this company");
        }

        if (!existingCustomer.getContactNumber().equals(dto.getContactNumber()) &&
                customerRepository.existsByContactNumberAndCompanyId(dto.getContactNumber(), companyId)) {
            throw new DuplicateResourceException("Customer with phone number already exists in this company");
        }

        existingCustomer.setCustomerName(dto.getCustomerName());
        existingCustomer.setCompanyName(dto.getCompanyName());
        existingCustomer.setEmail(dto.getEmail());
        existingCustomer.setContactNumber(dto.getContactNumber());
        existingCustomer.setAddress(dto.getAddress());
        existingCustomer.setGst(dto.getGst());
        existingCustomer.setLeadId(dto.getLeadId());

        if (dto.getAddressDetails() != null) {
            existingCustomer.setAddressDetails(
                    Customer.AddressDetails.builder()
                            .address(dto.getAddressDetails().getAddress())
                            .city(dto.getAddressDetails().getCity())
                            .state(dto.getAddressDetails().getState())
                            .build()
            );
        } else {
            existingCustomer.setAddressDetails(null);
        }

        return customerRepository.save(existingCustomer);
    }

    // ---------------------- GET ALL ----------------------
    public List<Customer> getAllCustomers(String companyId) {
        return customerRepository.findByCompanyId(companyId);
    }

    // ---------------------- GET BY ID ----------------------
    public Customer getCustomerById(String companyId, String customerId) {
        return customerRepository.findByCustomerIdAndCompanyId(customerId, companyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found in this company with ID: " + customerId));
    }

    // ---------------------- GET BY LEAD ----------------------
    public List<Customer> getCustomersByLeadId(String companyId, String leadId) {
        return customerRepository.findByLeadIdAndCompanyId(leadId, companyId);
    }

    // ---------------------- GET BY EMAIL ----------------------
    public Customer getCustomerByEmail(String companyId, String email) {
        return customerRepository.findByEmailAndCompanyId(email, companyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found in this company with email: " + email));
    }

    // ---------------------- EXISTS ----------------------
    public boolean customerExistsByEmail(String companyId, String email) {
        return customerRepository.existsByEmailAndCompanyId(email, companyId);
    }

    // ---------------------- RESPONSE MAPPING ----------------------
    public CustomerResponse mapToResponse(Customer customer) {
        return CustomerResponse.builder()
                .customerId(customer.getCustomerId())
                .companyId(customer.getCompanyId())
                .customerName(customer.getCustomerName())
                .companyName(customer.getCompanyName())
                .email(customer.getEmail())
                .contactNumber(customer.getContactNumber())
                .address(customer.getAddress())
                .leadId(customer.getLeadId())
                .addressDetails(customer.getAddressDetails() != null ?
                        CustomerResponse.AddressDetails.builder()
                                .address(customer.getAddressDetails().getAddress())
                                .city(customer.getAddressDetails().getCity())
                                .state(customer.getAddressDetails().getState())
                                .build()
                        : null)
                .build();
    }
}
