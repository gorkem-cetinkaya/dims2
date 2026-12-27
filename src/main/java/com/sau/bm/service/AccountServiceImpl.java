package com.sau.bm.service;

import com.sau.bm.dtos.AccountDTO;
import com.sau.bm.exception.ErrorMessages;
import com.sau.bm.exception.InvalidBalanceException;
import com.sau.bm.exception.ResourceAlreadyExistsException;
import com.sau.bm.exception.ResourceInUseException;
import com.sau.bm.exception.ResourceNotFoundException;
import com.sau.bm.model.Account;
import com.sau.bm.repository.AccountRepository;
import com.sau.bm.repository.LoanRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AccountServiceImpl implements AccountService {
    private final AccountRepository accountRepository;
    private final LoanRepository loanRepository;

    public AccountServiceImpl(AccountRepository accountRepository, LoanRepository loanRepository) {
        this.accountRepository = accountRepository;
        this.loanRepository = loanRepository;
    }

    public AccountDTO getAccountById(long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.ERROR_ACCOUNT_NOT_FOUND + ": " + id)).viewAsAccountDTO();
    }

    public List<AccountDTO> getAllAccounts() {
        return accountRepository.findAll().stream().map(Account::viewAsAccountDTO).toList();
    }

    public AccountDTO createAccount(AccountDTO accountDTO) {
        if (accountRepository.findById(accountDTO.getId()).isPresent()) {
            throw new ResourceAlreadyExistsException(ErrorMessages.ERROR_ACCOUNT_ALREADY_EXIST + accountDTO.getId());
        }
        check(accountDTO);
        Account account = new Account(0, accountDTO.getBranch(), accountDTO.getBalance());
        return accountRepository.save(account).viewAsAccountDTO();
    }

    public AccountDTO updateAccount(long id, AccountDTO accountDTO) {
        // Entity'yi repository'den çekiyoruz.
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.ERROR_ACCOUNT_NOT_FOUND + ": " + id));

        check(accountDTO);

        // Entity üzerinde güncelleme yapıyoruz.
        account.setBalance(accountDTO.getBalance());
        account.setBranch(accountDTO.getBranch());

        // Güncellenmiş entity'yi kaydediyoruz.
        Account updated = accountRepository.save(account);
        return updated.viewAsAccountDTO();
    }


    public void deleteAccount(long id) {
        accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.ERROR_ACCOUNT_NOT_FOUND + ": " + id));
        if (loanRepository.existsByAccountId(id)) {
            throw new ResourceInUseException("Delete the loans of this account first");
        }
        accountRepository.deleteById(id);
    }

    private void check(AccountDTO accountDTO) {
        Rules.text("Branch", accountDTO.getBranch(), 64);

        BigDecimal balance = accountDTO.getBalance();
        if (balance == null) {
            throw new InvalidBalanceException("Balance is required");
        }
        if (balance.signum() < 0) {
            throw new InvalidBalanceException("Balance cannot be negative");
        }
        if (!Rules.fits(balance)) {
            throw new InvalidBalanceException("Balance can have at most 13 digits and 2 decimals");
        }
    }
}
