// Dados de exemplo para o RotaCerta (1.2)
// Como usar: entre no RotaCerta (http://localhost:3000), aperte F12, abra a aba Console,
// cole este código e aperte Enter. Ele usa a sessão que já está aberta nesta aba.
// Os dados são criados em volta da data de hoje: viagens dos últimos 10 dias e dos próximos 11.
// Pode rodar de novo: o que já existe é reaproveitado e nada é duplicado.
(async () => {
  const API = '/api'
  const FUSO = -3 // Brasília, sem horário de verão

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
    try { dados = texto ? JSON.parse(texto) : null } catch { /* resposta sem JSON */ }
    return { ok: resposta.ok, status: resposta.status, dados }
  }

  const motivo = (r) => r.dados?.choques?.length
    ? r.dados.choques.map((c) => c.mensagem).join(' | ')
    : (r.dados?.detail || r.dados?.title || `erro ${r.status}`)

  // Datas em volta de hoje, no horário de Brasília
  const agora = new Date(Date.now() + FUSO * 3600e3)
  const hoje = Date.UTC(agora.getUTCFullYear(), agora.getUTCMonth(), agora.getUTCDate())
  const dia = (d) => new Date(hoje + d * 864e5).toISOString().slice(0, 10)
  const instante = (d, hora) => {
    const [h, m] = hora.split(':').map(Number)
    return new Date(hoje + d * 864e5 + (h - FUSO) * 3600e3 + m * 6e4).toISOString().replace('.000Z', 'Z')
  }
  const diaCurto = (d) => dia(d).split('-').reverse().slice(0, 2).join('/')
  const dataCurta = (iso) => iso.split('-').reverse().slice(0, 2).join('/')
  const NOME_AFASTAMENTO = { FERIAS: 'férias', ATESTADO: 'atestado', FOLGA: 'folga', LICENCA: 'licença', OUTRO: 'outro motivo' }
  const NOME_SITUACAO = { AGENDADA: 'agendada', EM_ANDAMENTO: 'em andamento', CONCLUIDA: 'concluída', CANCELADA: 'cancelada' }
  const reais = (valor) => Number(valor).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })

  const ORIGEM = 'Praça Cívica, Goiânia, GO'
  const PRECO = { GASOLINA: 6.29, ETANOL: 4.19, DIESEL: 6.05 }

  const veiculos = [
    { prefixo: 'CR-01', tipo: 'CARRO', marca: 'Fiat', modelo: 'Cronos Drive 1.3', ano: 2023, placa: 'RBX4E21', lugares: 4, categoriaCnh: 'B', consumos: { GASOLINA: 13.5, ETANOL: 9.4 } },
    { prefixo: 'CR-02', tipo: 'CARRO', marca: 'Chevrolet', modelo: 'Onix LT 1.0', ano: 2022, placa: 'SGT2B87', lugares: 4, categoriaCnh: 'B', consumos: { GASOLINA: 14.2, ETANOL: 9.8 } },
    { prefixo: 'CMT-01', tipo: 'CAMINHONETE', marca: 'Toyota', modelo: 'Hilux SRV 2.8', ano: 2021, placa: 'QWE7H30', lugares: 4, categoriaCnh: 'B', consumos: { DIESEL: 10.5 } },
    { prefixo: 'VAN-01', tipo: 'VAN', marca: 'Mercedes-Benz', modelo: 'Sprinter 416', ano: 2022, placa: 'RFA1C45', lugares: 15, categoriaCnh: 'D', consumos: { DIESEL: 9 } },
    { prefixo: 'VAN-02', tipo: 'VAN', marca: 'Renault', modelo: 'Master Minibus', ano: 2020, placa: 'PQR3D19', lugares: 12, categoriaCnh: 'D', consumos: { DIESEL: 9.5 } },
    { prefixo: 'CM-01', tipo: 'CAMINHAO', marca: 'Volkswagen', modelo: 'Delivery 11.180', ano: 2019, placa: 'OGX8J62', lugares: 2, categoriaCnh: 'C', consumos: { DIESEL: 5.5 } },
    { prefixo: 'G-01', tipo: 'GUINCHO', marca: 'Iveco', modelo: 'Daily 70C17 plataforma', ano: 2020, placa: 'SKL5A04', lugares: 1, categoriaCnh: 'C', consumos: { DIESEL: 7 } },
  ]

  const motoristas = [
    { nome: 'João Pereira', telefone: '(62) 98101-2201', categoriaCnh: 'D', validadeCnh: dia(600) },
    { nome: 'Ana Rocha', telefone: '(62) 98101-2202', categoriaCnh: 'D', validadeCnh: dia(420) },
    { nome: 'Carlos Lima', telefone: '(62) 98101-2203', categoriaCnh: 'E', validadeCnh: dia(900) },
    { nome: 'Maria Souza', telefone: '(62) 98101-2204', categoriaCnh: 'B', validadeCnh: dia(300) },
    { nome: 'Rafael Nunes', telefone: '(62) 98101-2205', categoriaCnh: 'AC', validadeCnh: dia(700) },
    { nome: 'Paula Ribeiro', telefone: '(62) 98101-2206', categoriaCnh: 'AB', validadeCnh: dia(25) },
  ]

  const afastamentos = [
    { motorista: 'Ana Rocha', tipo: 'FERIAS', inicio: dia(-2), fim: dia(8) },
    { motorista: 'Maria Souza', tipo: 'FOLGA', inicio: dia(3), fim: dia(3) },
    { motorista: 'Carlos Lima', tipo: 'ATESTADO', inicio: dia(9), fim: dia(10) },
    { motorista: 'Rafael Nunes', tipo: 'OUTRO', inicio: dia(12), fim: dia(13), observacao: 'Curso de direção defensiva' },
  ]

  const passageiros = [
    ['Beatriz Alves', 'MAT1001'], ['Luana Martins', 'MAT1002'], ['Thiago Costa', 'MAT1003'], ['Fernanda Gomes', 'MAT1004'],
    ['Gustavo Araújo', 'MAT1005'], ['Camila Duarte', 'MAT1006'], ['Diego Moreira', 'MAT1007'], ['Juliana Freitas', 'MAT1008'],
    ['Marcelo Teixeira', 'MAT1009'], ['Renata Barros', 'MAT1010'], ['André Carvalho', 'MAT1011'], ['Patrícia Lopes', 'MAT1012'],
    ['Eduardo Ramos', 'MAT1013'], ['Larissa Pinto', 'MAT1014'], ['Vinícius Cardoso', null], ['Sofia Nogueira', null],
  ].map(([nome, documento], i) => ({ nome, documento, telefone: `(62) 99230-${String(4101 + i)}` }))

  const de = (a, b) => Array.from({ length: b - a + 1 }, (_, i) => a + i) // passageiros a..b (numeração começa em 1)

  // d = dias a partir de hoje; dr = dia do retorno (padrão: o mesmo da saída)
  const viagens = [
    { d: -10, saida: '07:00', retorno: '18:00', veiculo: 'VAN-01', motorista: 'João Pereira', p: de(1, 8), destinos: ['Pirenópolis, GO'], km: 250, comb: 'DIESEL', obs: 'Visita técnica ao centro histórico',
      despesas: [['ALIMENTACAO', 'Almoço da equipe', 184.5], ['ESTACIONAMENTO', 'Estacionamento no centro', 25]] },
    { d: -8, saida: '08:00', retorno: '12:30', veiculo: 'CR-01', motorista: 'Maria Souza', p: [9, 10], destinos: ['Trindade, GO'], km: 50, comb: 'GASOLINA', obs: 'Reunião na secretaria municipal' },
    { d: -7, dr: -6, saida: '06:00', retorno: '19:00', veiculo: 'CM-01', motorista: 'Carlos Lima', p: [11], destinos: ['Rio Verde, GO'], km: 460, comb: 'DIESEL', obs: 'Entrega de equipamentos',
      despesas: [['HOSPEDAGEM', 'Hotel em Rio Verde', 160], ['ALIMENTACAO', 'Refeições na estrada', 96.4], ['PEDAGIO', 'Pedágios da BR-060', 42.6]] },
    { d: -5, saida: '13:00', retorno: '17:00', veiculo: 'G-01', motorista: 'Rafael Nunes', p: [], destinos: ['Senador Canedo, GO'], km: 40, comb: 'DIESEL', obs: 'Remoção de carro com pane' },
    { d: -3, saida: '07:30', retorno: '16:00', veiculo: 'CMT-01', motorista: 'Carlos Lima', p: [12, 13, 14], destinos: ['Goianésia, GO'], km: 350, comb: 'DIESEL', obs: 'Vistoria em obra',
      despesas: [['ALIMENTACAO', 'Almoço', 118]] },
    { d: -2, saida: '09:00', retorno: '11:00', veiculo: 'CR-02', motorista: 'Paula Ribeiro', p: [15], destinos: ['Aparecida de Goiânia, GO'], km: 30, comb: 'ETANOL', obs: 'Entrega de documentos' },
    { d: -1, saida: '08:00', retorno: '12:00', veiculo: 'VAN-02', motorista: 'João Pereira', p: [1, 2], destinos: ['Anápolis, GO'], km: 112, comb: 'DIESEL', obs: 'Evento no polo industrial',
      cancelar: 'Evento adiado pela organização' },
    { d: 0, saida: '06:30', retorno: '19:00', veiculo: 'VAN-01', motorista: 'João Pereira', p: de(1, 7), destinos: ['Caldas Novas, GO'], km: 340, comb: 'DIESEL', obs: 'Encontro regional da equipe' },
    { d: 0, saida: '08:00', retorno: '12:00', veiculo: 'CR-01', motorista: 'Maria Souza', p: [8], destinos: ['Senador Canedo, GO', 'Bela Vista de Goiás, GO'], km: 95, comb: 'GASOLINA', obs: 'Visita a duas unidades' },
    { d: 0, saida: '12:00', retorno: '16:00', veiculo: 'CR-01', motorista: 'Rafael Nunes', p: [9, 10], destinos: ['Trindade, GO'], km: 50, comb: 'ETANOL', obs: 'Treinamento na unidade de Trindade' },
    { d: 1, saida: '07:00', retorno: '20:00', veiculo: 'CMT-01', motorista: 'Carlos Lima', p: [11, 12, 13], destinos: ['Anápolis, GO', 'Brasília, DF'], km: 416, comb: 'DIESEL', obs: 'Reunião com fornecedores' },
    { d: 2, dr: 3, saida: '05:00', retorno: '20:00', veiculo: 'CM-01', motorista: 'Rafael Nunes', p: [14], destinos: ['Itumbiara, GO'], km: 410, comb: 'DIESEL', obs: 'Transporte de mobiliário' },
    { d: 3, saida: '08:00', retorno: '17:00', veiculo: 'VAN-02', motorista: 'João Pereira', p: de(1, 9), destinos: ['Pirenópolis, GO'], km: 250, comb: 'DIESEL', obs: 'Passeio de integração' },
    { d: 4, saida: '07:00', retorno: '12:00', veiculo: 'CR-02', motorista: 'Paula Ribeiro', p: [15, 16], destinos: ['Trindade, GO'], km: 50, comb: 'GASOLINA', obs: 'Visita a fornecedor' },
    { d: 5, saida: '06:00', retorno: '18:00', veiculo: 'VAN-01', motorista: 'Carlos Lima', p: de(1, 12), destinos: ['Caldas Novas, GO', 'Rio Quente, GO'], km: 380, comb: 'DIESEL', obs: 'Congresso estadual' },
    { d: 6, saida: '09:00', retorno: '15:00', veiculo: 'G-01', motorista: 'Rafael Nunes', p: [13], destinos: ['Anápolis, GO'], km: 112, comb: 'DIESEL', obs: 'Remoção de caminhão com pane' },
    { d: 8, saida: '07:00', retorno: '19:00', veiculo: 'VAN-01', motorista: 'João Pereira', p: de(1, 8), destinos: ['Jaraguá, GO'], km: 240, comb: 'DIESEL', obs: 'Visita a cooperativa' },
    { d: 11, saida: '07:00', retorno: '16:00', veiculo: 'VAN-02', motorista: 'Ana Rocha', p: de(9, 14), destinos: ['Anápolis, GO'], km: 112, comb: 'DIESEL', obs: 'Feira de negócios' },
    { d: 11, saida: '08:00', retorno: '12:00', veiculo: 'CR-01', motorista: 'Maria Souza', p: [15], destinos: ['Aparecida de Goiânia, GO'], km: 30, comb: 'GASOLINA', obs: 'Entrega de documentos' },
  ]

  try {
    console.log('%cRotaCerta: criando dados de exemplo…', 'font-weight:bold;font-size:14px;color:#0a6b48')

    // Veículos
    const idVeiculo = {}
    for (const v of (await chamar('GET', '/veiculos?incluirInativos=true')).dados ?? []) idVeiculo[v.prefixo] = v.id
    for (const v of veiculos) {
      if (idVeiculo[v.prefixo]) continue
      const r = await chamar('POST', '/veiculos', v)
      if (r.ok) { idVeiculo[v.prefixo] = r.dados.id; console.log(`+ veículo ${v.prefixo} ${v.modelo}`) }
      else console.warn(`! veículo ${v.prefixo}: ${motivo(r)}`)
    }

    // Motoristas
    const idMotorista = {}
    for (const m of (await chamar('GET', '/motoristas?incluirInativos=true')).dados ?? []) idMotorista[m.nome] = m.id
    for (const m of motoristas) {
      if (idMotorista[m.nome]) continue
      const r = await chamar('POST', '/motoristas', m)
      if (r.ok) { idMotorista[m.nome] = r.dados.id; console.log(`+ motorista ${m.nome} (CNH ${m.categoriaCnh})`) }
      else console.warn(`! motorista ${m.nome}: ${motivo(r)}`)
    }

    // Passageiros
    const idPassageiro = {}
    for (const p of (await chamar('GET', '/passageiros?incluirInativos=true')).dados ?? []) idPassageiro[p.nome] = p.id
    for (const p of passageiros) {
      if (idPassageiro[p.nome]) continue
      const r = await chamar('POST', '/passageiros', p)
      if (r.ok) idPassageiro[p.nome] = r.dados.id
      else console.warn(`! passageiro ${p.nome}: ${motivo(r)}`)
    }
    console.log(`+ ${passageiros.filter((p) => idPassageiro[p.nome]).length} passageiros prontos`)

    // Afastamentos (antes das viagens, para a agenda já respeitá-los)
    for (const a of afastamentos) {
      const id = idMotorista[a.motorista]
      if (!id) continue
      const existentes = (await chamar('GET', `/motoristas/${id}/afastamentos`)).dados ?? []
      if (existentes.some((e) => e.inicio === a.inicio && e.tipo === a.tipo)) continue
      const r = await chamar('POST', `/motoristas/${id}/afastamentos`, { tipo: a.tipo, inicio: a.inicio, fim: a.fim, observacao: a.observacao ?? null })
      if (r.ok) console.log(`+ afastamento: ${a.motorista}, ${NOME_AFASTAMENTO[a.tipo]} ${a.inicio === a.fim ? `em ${dataCurta(a.inicio)}` : `de ${dataCurta(a.inicio)} a ${dataCurta(a.fim)}`}`)
      else console.warn(`! afastamento de ${a.motorista}: ${motivo(r)}`)
    }

    // Viagens
    const provedor = (await chamar('GET', '/mapa/provedor')).dados
    let usarMapa = provedor && !provedor.simulado
    console.log(usarMapa
      ? 'Distâncias calculadas pelo OpenRouteService (pode levar alguns segundos por viagem).'
      : 'Sem chave do mapa: usando distâncias aproximadas informadas à mão.')

    const jaAgendadas = (await chamar('GET', `/viagens?de=${dia(-15)}&ate=${dia(15)}&incluirCanceladas=true`)).dados ?? []
    const resumo = []
    // Cada viagem nova ganha o próximo número de portaria, como na planilha da frota
    let portaria = Number((await chamar('GET', '/viagens/proxima-portaria')).dados?.portaria) || 1
    for (const v of viagens) {
      const saida = instante(v.d, v.saida)
      const retorno = instante(v.dr ?? v.d, v.retorno)
      const repetida = jaAgendadas.find((j) => j.veiculo?.prefixo === v.veiculo && new Date(j.saida).getTime() === new Date(saida).getTime())
      if (repetida) continue

      const corpo = {
        veiculoId: idVeiculo[v.veiculo],
        motoristaId: idMotorista[v.motorista],
        passageiroIds: v.p.map((n) => idPassageiro[passageiros[n - 1].nome]).filter(Boolean),
        saida, retorno,
        origem: ORIGEM,
        destinos: v.destinos,
        retornaAOrigem: true,
        combustivel: v.comb,
        precoLitro: PRECO[v.comb],
        observacao: v.obs,
        portaria: String(portaria),
      }
      let r = await chamar('POST', '/viagens', usarMapa ? corpo : { ...corpo, distanciaKm: v.km })
      if (!r.ok && usarMapa && (r.status === 422 || r.status === 503)) {
        if (r.status === 503) {
          usarMapa = false
          console.warn('O mapa não respondeu. Seguindo com distâncias informadas à mão.')
        }
        r = await chamar('POST', '/viagens', { ...corpo, distanciaKm: v.km })
      }
      if (!r.ok) { console.warn(`! viagem ${diaCurto(v.d)} ${v.veiculo} para ${v.destinos.join(', ')}: ${motivo(r)}`); continue }

      const viagem = r.dados
      portaria += 1
      for (const [categoria, descricao, valor] of v.despesas ?? []) {
        const rd = await chamar('POST', `/viagens/${viagem.id}/despesas`, { categoria, descricao, valor })
        if (!rd.ok) console.warn(`! despesa "${descricao}": ${motivo(rd)}`)
      }
      if (v.cancelar) await chamar('POST', `/viagens/${viagem.id}/cancelamento`, { motivo: v.cancelar })

      const atualizada = (await chamar('GET', `/viagens/${viagem.id}`)).dados ?? viagem
      resumo.push({
        Portaria: viagem.portaria,
        Dia: diaCurto(v.d),
        Saída: v.saida,
        Retorno: (v.dr ?? v.d) === v.d ? v.retorno : `${diaCurto(v.dr)} ${v.retorno}`,
        Veículo: v.veiculo,
        Motorista: v.motorista,
        Destinos: v.destinos.map((d) => d.replace(/, (GO|DF)$/, '')).join(' → '),
        Passageiros: corpo.passageiroIds.length,
        Km: Number(atualizada.distanciaKm),
        Custo: reais(atualizada.custos?.total ?? 0),
        Situação: v.cancelar ? 'cancelada' : (NOME_SITUACAO[atualizada.situacao] ?? atualizada.situacao),
      })
    }
    if (resumo.length) {
      console.log(`+ ${resumo.length} viagens agendadas:`)
      console.table(resumo)
    } else {
      console.log('As viagens de exemplo já estavam na agenda.')
    }

    // Dois pedidos que o sistema deve recusar, para ver as regras funcionando
    console.log('%cTestando as regras: estes dois pedidos devem ser recusados', 'font-weight:bold;color:#b45309')
    const testes = [
      {
        titulo: `VAN-02 hoje das 10:00 às 14:00 com João Pereira, Beatriz Alves e Juliana Freitas (os três já estão em outras viagens)`,
        corpo: { veiculoId: idVeiculo['VAN-02'], motoristaId: idMotorista['João Pereira'], passageiroIds: [idPassageiro['Beatriz Alves'], idPassageiro['Juliana Freitas']] },
        d: 0, saida: '10:00', retorno: '14:00',
      },
      {
        titulo: `Maria Souza (CNH B) dirigindo o caminhão CM-01 (exige C) em ${diaCurto(6)}`,
        corpo: { veiculoId: idVeiculo['CM-01'], motoristaId: idMotorista['Maria Souza'], passageiroIds: [] },
        d: 6, saida: '08:00', retorno: '12:00',
      },
    ]
    for (const t of testes) {
      const r = await chamar('POST', '/viagens', {
        ...t.corpo,
        saida: instante(t.d, t.saida), retorno: instante(t.d, t.retorno),
        origem: ORIGEM, destinos: ['Anápolis, GO'], retornaAOrigem: true, distanciaKm: 112,
        combustivel: 'DIESEL', precoLitro: PRECO.DIESEL, observacao: 'Teste de regra',
      })
      console.log(`→ ${t.titulo}`)
      if (r.ok) {
        console.warn('  Atenção: o pedido foi aceito. Apagando a viagem de teste.')
        await chamar('DELETE', `/viagens/${r.dados.id}`)
      } else if (r.dados?.choques?.length) {
        r.dados.choques.forEach((c) => console.log(`  ✗ ${c.mensagem}`))
      } else {
        console.log(`  ✗ ${motivo(r)}`)
      }
    }

    console.log('%cPronto! Atualize a página (F5) e abra a Agenda.', 'font-weight:bold;font-size:14px;color:#0a6b48')
  } catch (erro) {
    console.error(erro.message || erro)
  }
})()
