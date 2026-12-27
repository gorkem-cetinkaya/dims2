package com.sau.bm;

import com.sau.bm.dtos.CustomerDTO;
import com.sau.bm.exception.ResourceNotFoundException;
import com.sau.bm.model.Account;
import com.sau.bm.model.Customer;
import com.sau.bm.model.Loan;
import com.sau.bm.repository.AccountRepository;
import com.sau.bm.repository.CustomerRepository;
import com.sau.bm.repository.LoanRepository;
import com.sau.bm.service.CustomerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** What the API refuses, the forms on the pages have to refuse too, and with the same words. */
@SpringBootTest
@AutoConfigureMockMvc
class RulesTests {

    private static final String TOO_MUCH = "Amount cannot exceed account balance";

    @Autowired private MockMvc mvc;
    @Autowired private AccountRepository accounts;
    @Autowired private CustomerRepository customers;
    @Autowired private LoanRepository loans;
    @Autowired private CustomerService customerService;

    private long account;
    private long customer;

    @BeforeEach
    void oneCustomerAndOneAccount() {
        loans.deleteAll();
        accounts.deleteAll();
        customers.deleteAll();
        customer = customers.save(new Customer(0, "Ada", "Main Street 1", "Istanbul")).getId();
        account = accounts.save(new Account(0, "Sakarya", new BigDecimal("100.00"))).getId();
    }

    // ---------- ACCOUNTS ----------

    @ParameterizedTest
    @CsvSource(delimiter = '|', nullValues = "null", value = {
            "Izmir | -1               | Balance cannot be negative",
            "Izmir | null             | Balance is required",
            "Izmir | 12.345           | Balance can have at most 13 digits and 2 decimals",
            "Izmir | 10000000000000   | Balance can have at most 13 digits and 2 decimals",
            "' '   | 1                | Branch is required",
            "null  | 1                | Branch is required",
            "65    | 1                | Branch can have at most 64 characters"})
    void anAccountThatBreaksARuleIsNotSaved(String branch, String balance, String message) throws Exception {
        String name = "65".equals(branch) ? "x".repeat(65) : branch;
        String body = "{\"branch\": " + quoted(name) + ", \"balance\": " + balance + "}";

        refused(json(post("/account/add"), body), message);
        refused(json(put("/account/update/" + account), body), message);
        refusedOnPage(accountForm("/accounts/add", name, balance), "/accounts", message);
        refusedOnPage(accountForm("/accounts/update", name, balance).param("id", "" + account), "/accounts", message);

        Account same = accounts.findAll().get(0);
        assertEquals(1, accounts.count());
        assertEquals("Sakarya", same.getBranch());
        assertSameAmount("100", same.getBalance());
    }

    @Test
    void bothMakeAndChangeAnAccount() throws Exception {
        mvc.perform(json(post("/account/add"), "{\"branch\": \"Izmir\", \"balance\": 5.5}")).andExpect(status().isCreated());
        done(accountForm("/accounts/add", "x".repeat(64), "0"), "/accounts", "Account created successfully");
        assertEquals(3, accounts.count());

        done(accountForm("/accounts/update", "Bursa", "7").param("id", "" + account), "/accounts", "Account updated successfully");
        assertEquals("Bursa", accounts.findById(account).orElseThrow().getBranch());
        assertEquals(3, accounts.count());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.01", "12.340", "9999999999999.99"})
    void anAcceptedBalanceIsStoredAsItIs(String balance) throws Exception {
        mvc.perform(json(put("/account/update/" + account), "{\"branch\": \"Izmir\", \"balance\": " + balance + "}"))
                .andExpect(status().isOk());
        assertSameAmount(balance, accounts.findById(account).orElseThrow().getBalance());
    }

    @Test
    void theDatabaseGivesTheNumbers() throws Exception {
        mvc.perform(json(post("/account/add"), "{\"id\": 777, \"branch\": \"Izmir\", \"balance\": 1}")).andExpect(status().isCreated());
        mvc.perform(json(post("/account/add"), "{\"id\": " + account + ", \"branch\": \"Izmir\", \"balance\": 1}")).andExpect(status().isConflict());
        assertEquals(2, accounts.count());
        assertFalse(accounts.existsById(777L));
    }

    // ---------- CUSTOMERS ----------

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "name    | 0   | Name is required",
            "address | 0   | Address is required",
            "city    | 0   | City is required",
            "name    | 65  | Name can have at most 64 characters",
            "address | 129 | Address can have at most 128 characters",
            "city    | 65  | City can have at most 64 characters"})
    void aCustomerThatBreaksARuleIsNotSaved(String field, int length, String message) throws Exception {
        String value = length == 0 ? "  " : "x".repeat(length);
        String name = field.equals("name") ? value : "Can";
        String address = field.equals("address") ? value : "Second Street 2";
        String city = field.equals("city") ? value : "Bursa";

        refused(json(post("/customer/add"), customerBody(name, address, city)), message);
        refused(json(put("/customer/update/" + customer), customerBody(name, address, city)), message);
        refusedOnPage(customerForm("/customers/add", name, address, city), "/customers", message);
        refusedOnPage(customerForm("/customers/update", name, address, city).param("id", "" + customer), "/customers", message);

        assertEquals(1, customers.count());
        assertEquals("Ada", customers.findAll().get(0).getName());
    }

    @Test
    void anEmptyCustomerIsNotSaved() throws Exception {
        refused(json(post("/customer/add"), "{}"), "Name is required");
        assertEquals(1, customers.count());
    }

    @Test
    void theFormMakesChangesAndDeletesACustomer() throws Exception {
        done(customerForm("/customers/add", "x".repeat(64), "x".repeat(128), "x".repeat(64)), "/customers", "Customer created successfully");
        assertEquals(2, customers.count());

        done(customerForm("/customers/update", "Ada L.", "Second Street 2", "Bursa").param("id", "" + customer), "/customers", "Customer updated successfully");
        assertEquals("Ada L.", customers.findById(customer).orElseThrow().getName());

        done(post("/customers/delete").param("id", "" + customer), "/customers", "Customer deleted successfully");
        assertFalse(customers.existsById(customer));
    }

    @Test
    void aCustomerIsFoundThroughTheInterface() throws Exception {
        CustomerDTO found = customerService.getCustomerById(customer);
        assertNotNull(found);
        assertEquals("Ada", found.getName());
        assertThrows(ResourceNotFoundException.class, () -> customerService.getCustomerById(999));

        mvc.perform(get("/customer/get/" + customer)).andExpect(jsonPath("$.name").value("Ada"));
        mvc.perform(get("/customer/get/999")).andExpect(status().isNotFound());
    }

    // ---------- LOANS ----------

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "100.01 | " + TOO_MUCH,
            "-1     | Amount cannot be negative",
            "1.005  | Amount can have at most 13 digits and 2 decimals"})
    void aLoanThatBreaksARuleIsNotSaved(String amount, String message) throws Exception {
        long id = aLoanOf("40");

        refused(json(post("/loan/add"), loan(amount)), message);
        refused(json(put("/loan/update/" + id), loan(amount)), message);
        refusedOnPage(loanForm("/accounts/loan", amount), "/accounts", message);
        refusedOnPage(loanForm("/customers/loan", amount), "/customers", message);
        refusedOnPage(loanForm("/loans/update", amount).param("id", "" + id), "/loans", message);

        assertEquals(1, loans.count());
        assertSameAmount("40", loans.findById(id).orElseThrow().getAmount());
    }

    @Test
    void aLoanUpToTheBalanceIsSavedWithItsCustomerAndAccount() throws Exception {
        mvc.perform(json(post("/loan/add"), loan("100"))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerDTO.id").value(customer)).andExpect(jsonPath("$.accountDTO.id").value(account));
        mvc.perform(get("/loan/all"))
                .andExpect(jsonPath("$[0].customerDTO.name").value("Ada")).andExpect(jsonPath("$[0].accountDTO.branch").value("Sakarya"));
        done(loanForm("/accounts/loan", "100"), "/accounts", "Successfully loaned to account");
        done(loanForm("/customers/loan", "100"), "/customers", "Successfully loaned to customer");
        assertEquals(3, loans.count());

        long id = loans.findAll().get(0).getId();
        done(loanForm("/loans/update", "60").param("id", "" + id), "/loans", "Loan updated successfully");
        assertSameAmount("60", loans.findById(id).orElseThrow().getAmount());
    }

    @Test
    void aLoanNeedsADateACustomerAndAnAccount() throws Exception {
        refused(json(post("/loan/add"), loan("1").replace("\"2025-03-20\"", "null")), "Loan date is required");
        mvc.perform(json(post("/loan/add"), "{\"loanDate\": \"2025-03-20\", \"amount\": 1}")).andExpect(status().isNotFound());

        customer = 999;
        mvc.perform(json(post("/loan/add"), loan("1"))).andExpect(status().isNotFound());
        refusedOnPage(loanForm("/accounts/loan", "1"), "/accounts", "Customer not found: 999");
        assertEquals(0, loans.count());
    }

    @Test
    void nothingWithALoanIsDeleted() throws Exception {
        long id = aLoanOf("40");

        mvc.perform(delete("/customer/delete/" + customer)).andExpect(status().isConflict());
        mvc.perform(delete("/account/delete/" + account)).andExpect(status().isConflict());
        refusedOnPage(post("/customers/delete").param("id", "" + customer), "/customers", "Delete the loans of this customer first");
        refusedOnPage(post("/accounts/delete").param("id", "" + account), "/accounts", "Delete the loans of this account first");
        assertTrue(customers.existsById(customer) && accounts.existsById(account) && loans.existsById(id));

        done(post("/loans/delete").param("id", "" + id), "/loans", "Loan deleted successfully");
        mvc.perform(delete("/customer/delete/" + customer)).andExpect(status().isOk());
        done(post("/accounts/delete").param("id", "" + account), "/accounts", "Account deleted successfully");
        assertEquals(0, customers.count() + accounts.count());
    }

    // ---------- PAGES ----------

    @Test
    void thePagesShowWhatIsThere() throws Exception {
        aLoanOf("40");
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/accounts")).andExpect(status().isOk()).andExpect(content().string(containsString("Sakarya")));
        mvc.perform(get("/customers")).andExpect(status().isOk()).andExpect(content().string(containsString("Main Street 1")));
        mvc.perform(get("/loans")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Ada"))).andExpect(content().string(containsString("Sakarya")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/accounts", "/customers", "/loans"})
    void everyPageCanSayWhatWentWrong(String page) throws Exception {
        mvc.perform(get(page).flashAttr("error", TOO_MUCH)).andExpect(content().string(containsString(TOO_MUCH)));
    }

    @Test
    void aFormThatCantBeReadComesBackToo() throws Exception {
        String message = "Please check the numbers and the date";
        refusedOnPage(accountForm("/accounts/add", "Izmir", "abc"), "/accounts", message);
        refusedOnPage(loanForm("/accounts/loan", "abc"), "/accounts", message);
        refusedOnPage(post("/customers/loan").param("customerId", "" + customer).param("accountId", "" + account)
                .param("loanDate", "").param("amount", "1"), "/customers", message);
        assertEquals(1, accounts.count());
        assertEquals(0, loans.count());
    }

    private void refused(MockHttpServletRequestBuilder request, String message) throws Exception {
        mvc.perform(request).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(message));
    }

    private void refusedOnPage(MockHttpServletRequestBuilder form, String page, String message) throws Exception {
        mvc.perform(form).andExpect(redirectedUrl(page)).andExpect(flash().attribute("error", message));
    }

    private void done(MockHttpServletRequestBuilder form, String page, String message) throws Exception {
        mvc.perform(form).andExpect(redirectedUrl(page)).andExpect(flash().attribute("message", message));
    }

    private void assertSameAmount(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), () -> expected + " became " + actual);
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private String quoted(String text) {
        return text == null ? "null" : "\"" + text + "\"";
    }

    private MockHttpServletRequestBuilder accountForm(String address, String branch, String balance) {
        MockHttpServletRequestBuilder form = post(address);
        if (branch != null) form.param("branch", branch);
        if (balance != null) form.param("balance", balance);
        return form;
    }

    private String customerBody(String name, String address, String city) {
        return "{\"name\": \"%s\", \"address\": \"%s\", \"city\": \"%s\"}".formatted(name, address, city);
    }

    private MockHttpServletRequestBuilder customerForm(String page, String name, String address, String city) {
        return post(page).param("name", name).param("address", address).param("city", city);
    }

    private String loan(String amount) {
        return """
                {"loanDate": "2025-03-20", "amount": %s, "customerDTO": {"id": %d}, "accountDTO": {"id": %d}}
                """.formatted(amount, customer, account);
    }

    private MockHttpServletRequestBuilder loanForm(String address, String amount) {
        return post(address).param("customerId", "" + customer).param("accountId", "" + account)
                .param("loanDate", "2025-03-20").param("amount", amount);
    }

    private long aLoanOf(String amount) {
        return loans.save(new Loan(0, LocalDate.of(2025, 3, 20), new BigDecimal(amount),
                customers.findById(customer).orElseThrow(), accounts.findById(account).orElseThrow())).getId();
    }
}
