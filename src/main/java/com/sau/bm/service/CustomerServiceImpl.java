package com.sau.bm.service;

import com.sau.bm.dtos.CustomerDTO;
import com.sau.bm.exception.ResourceAlreadyExistsException;
import com.sau.bm.model.Customer;
import com.sau.bm.exception.ErrorMessages;
import com.sau.bm.exception.ResourceInUseException;
import com.sau.bm.exception.ResourceNotFoundException;
import com.sau.bm.repository.CustomerRepository;
import com.sau.bm.repository.LoanRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomerServiceImpl implements CustomerService {
    private final CustomerRepository customerRepository;
    private final LoanRepository loanRepository;

    public CustomerServiceImpl(CustomerRepository customerRepository, LoanRepository loanRepository) {
        this.customerRepository = customerRepository;
        this.loanRepository = loanRepository;
    }

    public CustomerDTO getCustomerById(long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.ERROR_CUSTOMER_NOT_FOUND + ": " + id)).viewAsCustomerDTO();
    }

    public List<CustomerDTO> getAllCustomers() {
        return customerRepository.findAll().stream().map(Customer::viewAsCustomerDTO).toList();
    }

    public CustomerDTO createCustomer(CustomerDTO customerDTO) {
        if (customerRepository.findById(customerDTO.getId()).isPresent()) {
            throw new ResourceAlreadyExistsException(ErrorMessages.ERROR_CUSTOMER_ALREADY_EXIST + customerDTO.getId());
        }
        check(customerDTO);
        Customer customer = new Customer(0, customerDTO.getName(), customerDTO.getAddress(), customerDTO.getCity());
        return customerRepository.save(customer).viewAsCustomerDTO();
    }

    public CustomerDTO updateCustomer(long id, CustomerDTO customerDTO) {
        // Öncelikle mevcut entity'yi repository'den çekiyoruz.
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + id));

        check(customerDTO);

        // DTO'dan gelen verilerle entity'yi güncelliyoruz.
        customer.setName(customerDTO.getName());
        customer.setAddress(customerDTO.getAddress());
        customer.setCity(customerDTO.getCity());

        // Güncellenmiş entity'yi kaydediyoruz ve DTO olarak döndürüyoruz.
        return customerRepository.save(customer).viewAsCustomerDTO();
    }

    public void deleteCustomer(long id) {
        customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.ERROR_CUSTOMER_NOT_FOUND + ": " + id));
        if (loanRepository.existsByCustomerId(id)) {
            throw new ResourceInUseException("Delete the loans of this customer first");
        }
        customerRepository.deleteById(id);
    }

    private void check(CustomerDTO customerDTO) {
        Rules.text("Name", customerDTO.getName(), 64);
        Rules.text("Address", customerDTO.getAddress(), 128);
        Rules.text("City", customerDTO.getCity(), 64);
    }
}
