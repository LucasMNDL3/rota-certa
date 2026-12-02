import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { Link, Navigate, useNavigate } from 'react-router'
import { z } from 'zod'
import { mensagemDeErro } from '../../api/cliente'
import { api } from '../../api/endpoints'
import { useAutenticacao } from '../../auth/contexto'
import { Aviso, Botao, Campo } from '../../components/ui'
import { TelaDeAcesso } from './TelaDeAcesso'

const esquema = z.object({
  nome: z.string().trim().min(1, 'Informe seu nome.').max(120),
  email: z.string().trim().min(1, 'Informe seu e-mail.').email('E-mail inválido.').max(160),
  senha: z.string().min(8, 'Use pelo menos 8 caracteres.').max(72, 'Use no máximo 72 caracteres.'),
})

type ValoresForm = z.infer<typeof esquema>

export function CriarContaPage() {
  const { entregador, entrar } = useAutenticacao()
  const navigate = useNavigate()

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<ValoresForm>({ resolver: zodResolver(esquema), defaultValues: { nome: '', email: '', senha: '' } })

  const registrar = useMutation({
    mutationFn: api.auth.registrar,
    onSuccess: (sessao) => {
      entrar(sessao)
      navigate('/', { replace: true })
    },
  })

  if (entregador) return <Navigate to="/" replace />

  return (
    <TelaDeAcesso titulo="Criar conta" subtitulo="Em seguida você cadastra seu veículo e abre a jornada do dia.">
      <form onSubmit={handleSubmit((v) => registrar.mutate(v))} noValidate className="grid gap-5">
        <Campo rotulo="Nome" autoComplete="name" erro={errors.nome?.message} {...register('nome')} />
        <Campo rotulo="E-mail" type="email" autoComplete="email" erro={errors.email?.message} {...register('email')} />
        <Campo
          rotulo="Senha"
          type="password"
          autoComplete="new-password"
          dica="Pelo menos 8 caracteres."
          erro={errors.senha?.message}
          {...register('senha')}
        />
        {registrar.isError && <Aviso>{mensagemDeErro(registrar.error)}</Aviso>}
        <Botao type="submit" largo carregando={registrar.isPending}>
          Criar conta
        </Botao>
      </form>
      <p className="mt-6 text-asfalto-suave">
        Já tem conta?{' '}
        <Link to="/entrar" className="font-semibold text-placa underline underline-offset-2">
          Entrar
        </Link>
      </p>
    </TelaDeAcesso>
  )
}
