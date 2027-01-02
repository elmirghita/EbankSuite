package org.example.customerservice.service;

import org.example.customerservice.entities.Customer;
import org.example.customerservice.repository.CustomerRepository;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomerService {
    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    // ----- Méthodes utilisées par l'API REST (droits vérifiés dans le contrôleur) -----

    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    public Customer findCustomerById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Customer Not Found"));
    }

    public Customer saveCustomer(Customer customer) {
        return customerRepository.save(customer);
    }

    public Customer findByEmail(String email) {
        return customerRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RuntimeException("Aucun client associé à " + email));
    }

    // ----- Seul outil MCP : réservé au chatbot (SERVICE_CHATBOT), l'email est fourni par son code -----

    @McpTool(name = "clientParEmail",
            description = "Fiche du client connecté, identifié par l'email de son compte E-Bank")
    public Customer clientParEmail(@McpToolParam(description = "email du client lié (fourni par le chatbot)") String email) {
        return findByEmail(email);
    }
}