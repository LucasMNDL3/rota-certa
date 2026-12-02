package br.com.rotacerta.mapa.aplicacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.mapa.aplicacao.porta.ProvedorDeMapas;
import br.com.rotacerta.mapa.dominio.Coordenada;
import br.com.rotacerta.mapa.dominio.LocalEncontrado;
import br.com.rotacerta.mapa.dominio.PerfilDeRota;
import br.com.rotacerta.mapa.dominio.Trajeto;
import br.com.rotacerta.mapa.dominio.Trecho;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ServicoDeRotasTest {

    private static final LocalEncontrado ORIGEM = new LocalEncontrado("Origem", new Coordenada(-16.68, -49.25));
    private static final LocalEncontrado DESTINO = new LocalEncontrado("Destino", new Coordenada(-16.70, -49.27));

    @Mock
    private ProvedorDeMapas provedor;

    private ServicoDeRotas servico;

    @BeforeEach
    void configurar() {
        servico = new ServicoDeRotas(provedor);
    }

    @Test
    void geocodificaOsDoisEnderecosECalculaARota() {
        when(provedor.geocodificar("Rua A")).thenReturn(Optional.of(ORIGEM));
        when(provedor.geocodificar("Rua B")).thenReturn(Optional.of(DESTINO));
        when(provedor.rotear(ORIGEM.coordenada(), DESTINO.coordenada(), PerfilDeRota.CARRO))
                .thenReturn(new Trecho(12_345, 900));

        Trajeto trajeto = servico.calcular("  Rua A ", "Rua B", PerfilDeRota.CARRO);

        assertThat(trajeto.distanciaKm()).isEqualByComparingTo("12.35");
        assertThat(trajeto.duracaoMinutos()).isEqualTo(15);
        assertThat(trajeto.origem()).isEqualTo(ORIGEM);
    }

    @Test
    void enderecoNaoEncontradoGeraMensagemComOEndereco() {
        when(provedor.geocodificar("Rua Inexistente")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.calcular("Rua Inexistente", "Rua B", PerfilDeRota.MOTO))
                .isInstanceOf(EnderecoNaoEncontradoException.class)
                .hasMessageContaining("Rua Inexistente");
    }

    @Test
    void origemEDestinoNoMesmoPontoSaoRejeitados() {
        when(provedor.geocodificar("Rua A")).thenReturn(Optional.of(ORIGEM));
        when(provedor.geocodificar("Rua A, casa 2")).thenReturn(Optional.of(ORIGEM));

        assertThatThrownBy(() -> servico.calcular("Rua A", "Rua A, casa 2", PerfilDeRota.MOTO))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("mesmo local");
    }

    @Test
    void sugestoesExigemTresCaracteres() {
        assertThat(servico.sugerir("ru")).isEmpty();
        assertThat(servico.sugerir(null)).isEmpty();
        verifyNoInteractions(provedor);
    }
}
