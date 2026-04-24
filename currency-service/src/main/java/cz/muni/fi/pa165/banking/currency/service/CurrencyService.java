package cz.muni.fi.pa165.banking.currency.service;

import cz.muni.fi.pa165.banking.currency.data.model.Currency;
import cz.muni.fi.pa165.banking.currency.data.repository.CurrencyRepository;
import cz.muni.fi.pa165.banking.currency.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class CurrencyService {

    private final CurrencyRepository currencyRepository;

    public CurrencyService(CurrencyRepository currencyRepository) {
        this.currencyRepository = currencyRepository;
    }

    @Transactional(readOnly = true)
    public Currency findById(Long id) {
        return currencyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Currency not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public Currency findByCode(String code) {
        return currencyRepository.findByCodeIgnoreCase(normalizeCode(code))
                .orElseThrow(() -> new ResourceNotFoundException("Currency not found with code: " + code));
    }

    @Transactional(readOnly = true)
    public List<Currency> findAll() {
        return currencyRepository.findAll();
    }

    @Transactional
    public Currency create(Currency currency) {
        String normalizedCode = normalizeCode(currency.getCode());
        currency.setCode(normalizedCode);

        currencyRepository.findByCodeIgnoreCase(normalizedCode).ifPresent(existing -> {
            throw new IllegalArgumentException("Currency already exists with code: " + normalizedCode);
        });

        return currencyRepository.save(currency);
    }

    @Transactional
    public void deleteById(Long id) {
        findById(id);
        currencyRepository.deleteById(id);
    }

    private String normalizeCode(String code) {
        return code.toUpperCase(Locale.ROOT);
    }
}
