// Veículos desativados de exemplo para o RotaCerta
// Cria três veículos que saíram da frota (vendido, substituído, baixado), dá ao Uno uma viagem antiga
// para mostrar que o histórico continua, desativa os três e confere que um veículo desativado não entra na escala.
// Pode rodar de novo: o que já existe é reaproveitado.
(async () => {
  const API = '/api'
  const FUSO = -3

  const sessao = JSON.parse(localStorage.getItem('rotacerta.sessao') || 'null')
  if (!sessao?.token) {
    console.error('Entre no RotaCerta nesta aba e rode o código de novo.')
    return
  }

  async function chamar(metodo, caminho, corpo) {
    const resposta = await fetch(API + caminho, {
      method: metodo,
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${sessao.token}` },
      body: corpo === undefined ? undefined : JSON.stringify(corpo),
    })
    if (resposta.status === 401) throw new Error('A sessão expirou. Entre de novo no RotaCerta e rode o código outra vez.')
    const texto = await resposta.text()
    let dados = null
    try { dados = texto ? JSON.parse(texto) : null } catch { }
    return { ok: resposta.ok, status: resposta.status, dados }
  }
  const motivo = (r) => r.dados?.choques?.length
    ? r.dados.choques.map((c) => c.mensagem).join(' | ')
    : (r.dados?.detail || r.dados?.title || `erro ${r.status}`)

  const agora = new Date(Date.now() + FUSO * 3600e3)
  const hoje = Date.UTC(agora.getUTCFullYear(), agora.getUTCMonth(), agora.getUTCDate())
  const dia = (d) => new Date(hoje + d * 864e5).toISOString().slice(0, 10)
  const instante = (d, hora) => {
    const [h, m] = hora.split(':').map(Number)
    return new Date(hoje + d * 864e5 + (h - FUSO) * 3600e3 + m * 6e4).toISOString().replace('.000Z', 'Z')
  }

  const desativados = [
    { prefixo: 'CR-03', tipo: 'CARRO', marca: 'Fiat', modelo: 'Uno Way 1.0', ano: 2014, placa: 'NVB3H27', lugares: 4, categoriaCnh: 'B', consumos: { GASOLINA: 12.8, ETANOL: 8.9 }, motivo: 'vendido' },
    { prefixo: 'VAN-03', tipo: 'VAN', marca: 'Volkswagen', modelo: 'Kombi Lotação', ano: 2013, placa: 'NKQ6D58', lugares: 9, categoriaCnh: 'D', consumos: { GASOLINA: 8.4 }, motivo: 'substituída pela VAN-02' },
    { prefixo: 'CM-02', tipo: 'CAMINHAO', marca: 'Ford', modelo: 'Cargo 816', ano: 2011, placa: 'MZT9C40', lugares: 2, categoriaCnh: 'C', consumos: { DIESEL: 5.1 }, motivo: 'baixado após o fim da vida útil' },
  ]

  try {
    console.log('%cRotaCerta: criando veículos desativados de exemplo…', 'font-weight:bold;font-size:14px;color:#b34a0b')

    const veiculos = (await chamar('GET', '/veiculos?incluirInativos=true')).dados ?? []
    const motoristas = (await chamar('GET', '/motoristas')).dados ?? []
    const passageiros = (await chamar('GET', '/passageiros')).dados ?? []
    const idDe = (prefixo) => veiculos.find((v) => v.prefixo === prefixo)?.id

    // 1. Cadastra os que faltam (ainda ativos, para a viagem antiga poder ser registrada)
    for (const { motivo: _motivo, ...v } of desativados) {
      if (idDe(v.prefixo)) continue
      const r = await chamar('POST', '/veiculos', v)
      if (r.ok) { veiculos.push(r.dados); console.log(`+ veículo ${v.prefixo} ${v.marca} ${v.modelo} ${v.ano}`) }
      else console.warn(`! veículo ${v.prefixo}: ${motivo(r)}`)
    }

    // 2. Uma viagem antiga com o Uno, para mostrar que o histórico continua depois de desativar
    const uno = veiculos.find((v) => v.prefixo === 'CR-03')
    const maria = motoristas.find((m) => m.nome === 'Maria Souza') ?? motoristas.find((m) => ['B', 'C', 'D', 'E', 'AB', 'AC', 'AD', 'AE'].includes(m.categoriaCnh))
    const sofia = passageiros.find((p) => p.nome === 'Sofia Nogueira')
    if (uno?.ativo && maria) {
      const saida = instante(-14, '08:00')
      const jaTem = ((await chamar('GET', `/viagens?de=${dia(-14)}&ate=${dia(-14)}&veiculoId=${uno.id}&incluirCanceladas=true`)).dados ?? [])
        .some((v) => new Date(v.saida).getTime() === new Date(saida).getTime())
      if (!jaTem) {
        const corpo = {
          veiculoId: uno.id, motoristaId: maria.id, passageiroIds: sofia ? [sofia.id] : [],
          saida, retorno: instante(-14, '17:00'),
          origem: 'Praça Cívica, Goiânia, GO', destinos: ['Inhumas, GO'], retornaAOrigem: true,
          combustivel: 'GASOLINA', precoLitro: 6.29, observacao: 'Última viagem antes da venda',
        }
        let r = await chamar('POST', '/viagens', corpo)
        if (!r.ok && (r.status === 422 || r.status === 503)) r = await chamar('POST', '/viagens', { ...corpo, distanciaKm: 98 })
        if (r.ok) console.log(`+ viagem antiga do CR-03 para Inhumas em ${dia(-14).split('-').reverse().join('/')} com ${maria.nome}`)
        else console.warn(`! viagem antiga do CR-03: ${motivo(r)}`)
      }
    }

    // 3. Desativa os três
    for (const d of desativados) {
      const v = veiculos.find((x) => x.prefixo === d.prefixo)
      if (!v) continue
      if (!v.ativo) { console.log(`= ${d.prefixo} já estava desativado`); continue }
      const r = await chamar('DELETE', `/veiculos/${v.id}`)
      if (r.ok) console.log(`- ${d.prefixo} desativado (${d.motivo})`)
      else console.warn(`! não consegui desativar ${d.prefixo}: ${motivo(r)}`)
    }

    // 4. Confere a regra: veículo desativado não entra na escala
    const kombi = (await chamar('GET', '/veiculos?incluirInativos=true')).dados?.find((v) => v.prefixo === 'VAN-03')
    const motoristaD = motoristas.find((m) => ['D', 'E', 'AD', 'AE'].includes(m.categoriaCnh))
    if (kombi && !kombi.ativo && motoristaD) {
      console.log('%cTestando a regra: agendar com a VAN-03 desativada deve ser recusado', 'font-weight:bold;color:#b45309')
      const r = await chamar('POST', '/viagens', {
        veiculoId: kombi.id, motoristaId: motoristaD.id, passageiroIds: [],
        saida: instante(20, '08:00'), retorno: instante(20, '12:00'),
        origem: 'Praça Cívica, Goiânia, GO', destinos: ['Anápolis, GO'], retornaAOrigem: true, distanciaKm: 112,
        combustivel: 'GASOLINA', precoLitro: 6.29, observacao: 'Teste de regra',
      })
      if (r.ok) {
        console.warn('  Atenção: o pedido foi aceito. Apagando a viagem de teste.')
        await chamar('DELETE', `/viagens/${r.dados.id}`)
      } else {
        console.log(`  ✗ ${motivo(r)}`)
      }
    }

    const final = ((await chamar('GET', '/veiculos?incluirInativos=true')).dados ?? []).filter((v) => !v.ativo)
    console.table(final.map((v) => ({ Prefixo: v.prefixo, Veículo: `${v.marca ?? ''} ${v.modelo ?? ''} ${v.ano ?? ''}`.trim(), Placa: v.placa, Situação: 'desativado' })))
    console.log('%cPronto! Abra Veículos e marque "Mostrar desativados".', 'font-weight:bold;font-size:14px;color:#b34a0b')
  } catch (erro) {
    console.error(erro.message || erro)
  }
})()
