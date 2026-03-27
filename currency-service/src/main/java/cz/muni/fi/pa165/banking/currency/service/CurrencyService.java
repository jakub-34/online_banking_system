package cz.muni.fi.pa165.banking.currency.service;

import cz.muni.fi.pa165.banking.currency.data.model.Currency;
import cz.muni.fi.pa165.banking.currency.data.repository.CurrencyRepository;
import cz.muni.fi.pa165.banking.currency.exceptions.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CurrencyService {

    private final CurrencyRepository currencyRepository;

    @Autowired
    public CurrencyService(CurrencyRepository currencyRepository) {
        this.currencyRepository = currencyRepository;
    }

    public Currency findById(Long id) {
        return currencyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Currency not found with id: " + id));
    }

    public Currency findByCode(String code) {
        return currencyRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Currency not found with code: " + code));
    }

    public List<Currency> findAll() {
        return currencyRepository.findAll();
    }

    public Currency create(Currency currency) {
        currencyRepository.findByCode(currency.getCode()).ifPresent(existing -> {
            throw new IllegalArgumentException("Currency already exists with code: " + currency.getCode());
        });
        return currencyRepository.save(currency);
    }

    public void deleteById(Long id) {
        findById(id);
        currencyRepository.deleteById(id);
    }
}
