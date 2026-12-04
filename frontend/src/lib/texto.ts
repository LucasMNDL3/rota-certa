/** Busca sem diferenciar maiúsculas nem acentos: "jose" encontra "José". */
export const normalizarBusca = (texto: string) =>
  texto
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .toLowerCase()
    .trim()
