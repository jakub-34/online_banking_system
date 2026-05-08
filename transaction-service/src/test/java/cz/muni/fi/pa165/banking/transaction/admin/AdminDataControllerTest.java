package cz.muni.fi.pa165.banking.transaction.admin;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AdminDataControllerTest {

    @Mock
    private AdminDataService adminDataService;

    @InjectMocks
    private AdminDataController controller;

    @Test
    void seed_delegatesAndReturnsNoContent() {
        ResponseEntity<Void> response = controller.seed();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(adminDataService).reseed();
    }

    @Test
    void clear_delegatesAndReturnsNoContent() {
        ResponseEntity<Void> response = controller.clear();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(adminDataService).clear();
    }
}
