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
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ServicoDeRotasTest {

    private static final LocalEncontrado GOIANIA = new LocalEncontrado("Goiânia, GO", new Coordenada(-16.68, -49.25));
    private static final LocalEncontrado ANAPOLIS = new LocalEncontrado("Anápolis, GO", new Coordenada(-16.33, -48.95));
    private static final LocalEncontrado PIRENOPOLIS =
            new LocalEncontrado("Pirenópolis, GO", new Coordenada(-15.85, -48.96));

    @Mock
    private ProvedorDeMapas provedor;

    private ServicoDeRotas servico;

    @BeforeEach
    void configurar() {
        servico = new ServicoDeRotas(provedor);
    }

    @Test
    void passaPelosDestinosNaOrdemEVoltaAoInicio() {
        when(provedor.geocodificar("Goiânia")).thenReturn(Optional.of(GOIANIA));
        when(provedor.geocodificar("Anápolis")).thenReturn(Optional.of(ANAPOLIS));
        when(provedor.geocodificar("Pirenópolis")).thenReturn(Optional.of(PIRENOPOLIS));
        when(provedor.rotear(List.of(GOIANIA.coordenada(), ANAPOLIS.coordenada(), PIRENOPOLIS.coordenada(),
                GOIANIA.coordenada()), PerfilDeRota.PESADO)).thenReturn(new Trecho(312_345, 14_400));

        Trajeto trajeto = servico.calcular(List.of(" Goiânia ", "Anápolis", "Pirenópolis"), true, PerfilDeRota.PESADO);

        assertThat(trajeto.distanciaKm()).isEqualByComparingTo("312.35");
        assertThat(trajeto.duracaoMinutos()).isEqualTo(240);
        assertThat(trajeto.paradas()).containsExactly(GOIANIA, ANAPOLIS, PIRENOPOLIS);
    }

    @Test
    void semVoltaTerminaNoUltimoDestino() {
        when(provedor.geocodificar("Goiânia")).thenReturn(Optional.of(GOIANIA));
        when(provedor.geocodificar("Anápolis")).thenReturn(Optional.of(ANAPOLIS));
        when(provedor.rotear(List.of(GOIANIA.coordenada(), ANAPOLIS.coordenada()), PerfilDeRota.CARRO))
                .thenReturn(new Trecho(55_000, 3_000));

        assertThat(servico.calcular(List.of("Goiânia", "Anápolis"), false, PerfilDeRota.CARRO).distanciaKm())
                .isEqualByComparingTo("55.00");
    }

    @Test
    void localNaoEncontradoGeraMensagemComONome() {
        when(provedor.geocodificar("Goiânia")).thenReturn(Optional.of(GOIANIA));
        when(provedor.geocodificar("Cidade Inexistente")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.calcular(List.of("Goiânia", "Cidade Inexistente"), true, PerfilDeRota.CARRO))
                .isInstanceOf(EnderecoNaoEncontradoException.class)
                .hasMessageContaining("Cidade Inexistente");
    }

    @Test
    void todosOsLocaisNoMesmoPontoSaoRejeitados() {
        when(provedor.geocodificar("Goiânia")).thenReturn(Optional.of(GOIANIA));
        when(provedor.geocodificar("Goiânia, centro")).thenReturn(Optional.of(GOIANIA));

        assertThatThrownBy(() -> servico.calcular(List.of("Goiânia", "Goiânia, centro"), true, PerfilDeRota.CARRO))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("mesmo local");
    }

    @Test
    void exigeSaidaEDestino() {
        assertThatThrownBy(() -> servico.calcular(List.of("Goiânia"), true, PerfilDeRota.CARRO))
                .isInstanceOf(RegraDeNegocioException.class);
        verifyNoInteractions(provedor);
    }

    @Test
    void chaveDoCacheIgnoraMaiusculasEEspacos() {
        assertThat(ServicoDeRotas.chaveDoCache(List.of(" Goiânia", "ANÁPOLIS "), true, PerfilDeRota.CARRO))
                .isEqualTo(ServicoDeRotas.chaveDoCache(List.of("goiânia", "anápolis"), true, PerfilDeRota.CARRO));
    }

    @Test
    void sugestoesExigemTresCaracteres() {
        assertThat(servico.sugerir("an")).isEmpty();
        assertThat(servico.sugerir(null)).isEmpty();
        verifyNoInteractions(provedor);
    }
}
