package com.sau.bm.controller;

import com.sau.bm.dtos.AccountDTO;
import com.sau.bm.dtos.CustomerDTO;
import com.sau.bm.dtos.LoanDTO;
import com.sau.bm.exception.InvalidAmountException;
import com.sau.bm.exception.InvalidBalanceException;
import com.sau.bm.exception.InvalidInputException;
import com.sau.bm.exception.ResourceAlreadyExistsException;
import com.sau.bm.exception.ResourceInUseException;
import com.sau.bm.exception.ResourceNotFoundException;
import com.sau.bm.service.AccountService;
import com.sau.bm.service.CustomerService;
import com.sau.bm.service.LoanService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;

@Controller
@RequiredArgsConstructor
public class BankingController {

    // The same services as the API, so the pages follow the same rules.
    private final AccountService accountService;
    private final CustomerService customerService;
    private final LoanService loanService;

    @GetMapping("/")
    public String index(){
        return "index";
    }

    // ---------- ACCOUNTS ----------
    @GetMapping("/accounts")
    public String accountsPage(Model model){
        model.addAttribute("accounts", accountService.getAllAccounts());
        // Loan modalında müşteri seçmek için customers da lazım
        model.addAttribute("customers", customerService.getAllCustomers());
        return "accounts";
    }

    @PostMapping("/accounts/add")
    public String addAccount(@ModelAttribute AccountDTO account, RedirectAttributes redirectAttributes){
        accountService.createAccount(account);
        redirectAttributes.addFlashAttribute("message", "Account created successfully");
        return "redirect:/accounts";
    }

    @PostMapping("/accounts/update")
    public String updateAccount(@ModelAttribute AccountDTO account, RedirectAttributes redirectAttributes){
        accountService.updateAccount(account.getId(), account);
        redirectAttributes.addFlashAttribute("message", "Account updated successfully");
        return "redirect:/accounts";
    }

    @PostMapping("/accounts/delete")
    public String deleteAccount(@RequestParam Long id, RedirectAttributes redirectAttributes){
        accountService.deleteAccount(id);
        redirectAttributes.addFlashAttribute("message", "Account deleted successfully");
        return "redirect:/accounts";
    }

    @PostMapping("/accounts/loan")
    public String loanFromAccount(@RequestParam Long accountId,
                                  @RequestParam Long customerId,
                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate loanDate,
                                  @RequestParam BigDecimal amount,
                                  RedirectAttributes redirectAttributes){
        loanService.createLoan(loan(customerId, accountId, loanDate, amount));
        redirectAttributes.addFlashAttribute("message", "Successfully loaned to account");
        return "redirect:/accounts";
    }

    // ---------- CUSTOMERS ----------
    @GetMapping("/customers")
    public String customersPage(Model model){
        model.addAttribute("customers", customerService.getAllCustomers());
        model.addAttribute("accounts", accountService.getAllAccounts());
        return "customers";
    }

    @PostMapping("/customers/add")
    public String addCustomer(@ModelAttribute CustomerDTO customer, RedirectAttributes redirectAttributes){
        customerService.createCustomer(customer);
        redirectAttributes.addFlashAttribute("message", "Customer created successfully");
        return "redirect:/customers";
    }

    @PostMapping("/customers/update")
    public String updateCustomer(@ModelAttribute CustomerDTO customer, RedirectAttributes redirectAttributes){
        customerService.updateCustomer(customer.getId(), customer);
        redirectAttributes.addFlashAttribute("message", "Customer updated successfully");
        return "redirect:/customers";
    }

    @PostMapping("/customers/delete")
    public String deleteCustomer(@RequestParam Long id, RedirectAttributes redirectAttributes){
        customerService.deleteCustomer(id);
        redirectAttributes.addFlashAttribute("message", "Customer deleted successfully");
        return "redirect:/customers";
    }

    @PostMapping("/customers/loan")
    public String loanFromCustomer(@RequestParam Long customerId,
                                   @RequestParam Long accountId,
                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate loanDate,
                                   @RequestParam BigDecimal amount,
                                   RedirectAttributes redirectAttributes){
        loanService.createLoan(loan(customerId, accountId, loanDate, amount));
        redirectAttributes.addFlashAttribute("message", "Successfully loaned to customer");
        return "redirect:/customers";
    }

    // ---------- LOANS ----------
    @GetMapping("/loans")
    public String loansPage(Model model){
        model.addAttribute("loans", loanService.getAllLoans());
        model.addAttribute("customers", customerService.getAllCustomers());
        model.addAttribute("accounts", accountService.getAllAccounts());
        return "loans";
    }

    @PostMapping("/loans/update")
    public String updateLoan(@RequestParam Long id,
                             @RequestParam Long customerId,
                             @RequestParam Long accountId,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate loanDate,
                             @RequestParam BigDecimal amount,
                             RedirectAttributes redirectAttributes){
        loanService.updateLoan(id, loan(customerId, accountId, loanDate, amount));
        redirectAttributes.addFlashAttribute("message", "Loan updated successfully");
        return "redirect:/loans";
    }

    @PostMapping("/loans/delete")
    public String deleteLoan(@RequestParam Long id, RedirectAttributes redirectAttributes){
        loanService.deleteLoan(id);
        redirectAttributes.addFlashAttribute("message", "Loan deleted successfully");
        return "redirect:/loans";
    }

    /** When a rule is broken, the page of the form comes back and says which one. */
    @ExceptionHandler({InvalidBalanceException.class, InvalidAmountException.class, InvalidInputException.class,
            ResourceNotFoundException.class, ResourceAlreadyExistsException.class, ResourceInUseException.class})
    public String explain(RuntimeException problem, HttpServletRequest request, RedirectAttributes redirectAttributes){
        return backWith(problem.getMessage(), request, redirectAttributes);
    }

    /** A number or a date that can't be read doesn't get as far as the rules. */
    @ExceptionHandler({BindException.class, MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public String explainUnreadable(HttpServletRequest request, RedirectAttributes redirectAttributes){
        return backWith("Please check the numbers and the date", request, redirectAttributes);
    }

    private String backWith(String error, HttpServletRequest request, RedirectAttributes redirectAttributes){
        redirectAttributes.addFlashAttribute("error", error);
        String form = request.getRequestURI().substring(request.getContextPath().length());
        return "redirect:/" + form.split("/")[1]; // "/accounts/add" -> "/accounts"
    }

    private LoanDTO loan(Long customerId, Long accountId, LocalDate loanDate, BigDecimal amount){
        CustomerDTO customer = new CustomerDTO();
        customer.setId(customerId);
        AccountDTO account = new AccountDTO();
        account.setId(accountId);
        return new LoanDTO(0, loanDate, amount, customer, account);
    }
}
