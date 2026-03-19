package cz.muni.fi.pa165.banking.account.rest;

import cz.muni.fi.pa165.banking.account.api.CustomerBasicViewDto;
import cz.muni.fi.pa165.banking.account.api.CustomerCreateDto;
import cz.muni.fi.pa165.banking.account.api.CustomerDetailedViewDto;
import cz.muni.fi.pa165.banking.account.facade.CustomerFacade;
import cz.muni.fi.pa165.banking.account.util.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class CustomerRestControllerTest {

    @Mock
    private CustomerFacade customerFacade;

    @InjectMocks
    private CustomerRestController customerRestController;

    @Test
    void findAll_customersExist_returnsListOfBasicDtos() {
        List<CustomerBasicViewDto> expectedDtos = List.of(TestDataFactory.customerBasicViewDto());
        Mockito.when(customerFacade.findAll()).thenReturn(expectedDtos);

        List<CustomerBasicViewDto> result = customerRestController.findAll();

        assertThat(result).hasSize(1);
        assertThat(result.getFirst()).isEqualTo(expectedDtos.getFirst());
    }

    @Test
    void findById_customerFound_returnsOkWithDetailedDto() {
        CustomerDetailedViewDto expectedDto = TestDataFactory.customerDetailedViewDto();
        Mockito.when(customerFacade.findById(TestDataFactory.CUSTOMER_ID)).thenReturn(expectedDto);

        ResponseEntity<CustomerDetailedViewDto> response =
                customerRestController.findById(TestDataFactory.CUSTOMER_ID);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(expectedDto);
    }

    @Test
    void createCustomer_validDto_returnsCreatedWithDetailedDto() {
        CustomerCreateDto createDto = TestDataFactory.customerCreateDto();
        CustomerDetailedViewDto expectedDto = TestDataFactory.customerDetailedViewDto();
        Mockito.when(customerFacade.createCustomer(createDto)).thenReturn(expectedDto);

        ResponseEntity<CustomerDetailedViewDto> response =
                customerRestController.createCustomer(createDto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(expectedDto);
    }

    @Test
    void updateCustomer_validDto_returnsOkWithUpdatedDto() {
        CustomerCreateDto updateDto = TestDataFactory.customerCreateDto();
        CustomerDetailedViewDto expectedDto = TestDataFactory.customerDetailedViewDto();
        Mockito.when(customerFacade.updateCustomer(TestDataFactory.CUSTOMER_ID, updateDto))
                .thenReturn(expectedDto);

        ResponseEntity<CustomerDetailedViewDto> response =
                customerRestController.updateCustomer(TestDataFactory.CUSTOMER_ID, updateDto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(expectedDto);
    }

    @Test
    void deleteCustomer_customerExists_returnsNoContent() {
        Mockito.doNothing().when(customerFacade).deleteCustomer(TestDataFactory.CUSTOMER_ID);

        ResponseEntity<Void> response = customerRestController.deleteCustomer(TestDataFactory.CUSTOMER_ID);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        Mockito.verify(customerFacade).deleteCustomer(TestDataFactory.CUSTOMER_ID);
    }
}
