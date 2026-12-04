import type { Choque, Problema, Sessao } from '../types/api'

const CHAVE_SESSAO = 'rotacerta.sessao'
const BASE_URL = `${import.meta.env.VITE_API_URL ?? ''}/api`

/** Erro de uma chamada à API, com a mensagem pronta para o usuário. */
export class ErroApi extends Error {
  readonly status: number
  readonly erros: Record<string, string>
  /** Choques de horário, quando a agenda recusa uma viagem (409) */
  readonly choques: Choque[]

  constructor(status: number, mensagem: string, erros: Record<string, string> = {}, choques: Choque[] = []) {
    super(mensagem)
    this.name = 'ErroApi'
    this.status = status
    this.erros = erros
    this.choques = choques
  }
}

let aoExpirarSessao: (() => void) | null = null

/** Registra o que fazer quando o backend recusar o token (expirado ou inválido). */
export function quandoSessaoExpirar(acao: () => void) {
  aoExpirarSessao = acao
}

export function lerSessao(): Sessao | null {
  try {
    const salva = localStorage.getItem(CHAVE_SESSAO)
    if (!salva) return null
    const sessao = JSON.parse(salva) as Sessao
    // Sessões da versão 0.x (entregadores) não têm administrador e não valem mais
    if (!sessao.administrador || new Date(sessao.expiraEm).getTime() <= Date.now()) {
      localStorage.removeItem(CHAVE_SESSAO)
      return null
    }
    return sessao
  } catch {
    return null
  }
}

export function salvarSessao(sessao: Sessao | null) {
  if (sessao) localStorage.setItem(CHAVE_SESSAO, JSON.stringify(sessao))
  else localStorage.removeItem(CHAVE_SESSAO)
}

const MENSAGENS_PADRAO: Record<number, string> = {
  400: 'Confira os dados informados.',
  401: 'Sua sessão terminou. Entre de novo.',
  403: 'Você não tem acesso a isso.',
  404: 'Não encontramos o que você procurou.',
  409: 'Esse registro já existe.',
  422: 'Não foi possível concluir a operação.',
  503: 'Um serviço externo está fora do ar. Tente de novo em instantes.',
}

type Metodo = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'

export async function requisitar<T>(caminho: string, metodo: Metodo = 'GET', corpo?: unknown): Promise<T> {
  const sessao = lerSessao()
  const cabecalhos: Record<string, string> = { Accept: 'application/json' }
  if (corpo !== undefined) cabecalhos['Content-Type'] = 'application/json'
  if (sessao) cabecalhos.Authorization = `Bearer ${sessao.token}`

  let resposta: Response
  try {
    resposta = await fetch(`${BASE_URL}${caminho}`, {
      method: metodo,
      headers: cabecalhos,
      body: corpo === undefined ? undefined : JSON.stringify(corpo),
    })
  } catch {
    throw new ErroApi(0, 'Sem conexão com o servidor. Confira sua internet e tente de novo.')
  }

  if (resposta.status === 401 && sessao) {
    salvarSessao(null)
    aoExpirarSessao?.()
  }

  if (!resposta.ok) {
    const problema = (await resposta.json().catch(() => ({}))) as Problema
    throw new ErroApi(
      resposta.status,
      problema.detail ?? MENSAGENS_PADRAO[resposta.status] ?? 'Algo deu errado. Tente de novo.',
      problema.erros ?? {},
      problema.choques ?? [],
    )
  }

  if (resposta.status === 204) return undefined as T
  return (await resposta.json()) as T
}

/** Mensagem de qualquer erro, pronta para exibir. */
export function mensagemDeErro(erro: unknown): string {
  if (erro instanceof ErroApi) return erro.message
  return 'Algo deu errado. Tente de novo.'
}
