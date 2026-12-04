package br.com.rotacerta.mapa.dominio;

/** Tipo de veículo para o cálculo da rota. Cada provedor traduz para o seu próprio perfil. */
public enum PerfilDeRota {
    /** Carros, caminhonetes e vans. */
    CARRO,
    /** Caminhões e guinchos: evita vias com restrição para veículos pesados. */
    PESADO
}
