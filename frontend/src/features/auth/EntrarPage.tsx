import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { Navigate, useLocation, useNavigate } from 'react-router'
import { z } from 'zod'
import { mensagemDeErro } from '../../api/cliente'
import { api } from '../../api/endpoints'
import { useAutenticacao } from '../../auth/contexto'
import { Aviso, Botao, Campo } from '../../components/ui'
import { TelaDeAcesso } from './TelaDeAcesso'

const esquema = z.object({
  email: z.string().trim().min(1, 'Informe seu e-mail.').email('E-mail inválido.'),
  senha: z.string().min(1, 'Informe sua senha.'),
})

type ValoresForm = z.infer<typeof esquema>

export function EntrarPage() {
  const { administrador, entrar } = useAutenticacao()
  const navigate = useNavigate()
  const local = useLocation()
  const voltarPara = (local.state as { voltarPara?: string } | null)?.voltarPara ?? '/'

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<ValoresForm>({ resolver: zodResolver(esquema), defaultValues: { email: '', senha: '' } })

  const login = useMutation({
    mutationFn: api.auth.entrar,
    onSuccess: (sessao) => {
      entrar(sessao)
      navigate(voltarPara, { replace: true })
    },
  })

  if (administrador) return <Navigate to="/" replace />

  return (
    <TelaDeAcesso titulo="Entrar" subtitulo="Agenda da frota, motoristas e passageiros, sem choque de horário.">
      <form onSubmit={handleSubmit((v) => login.mutate(v))} noValidate className="grid gap-5">
        <Campo rotulo="E-mail" type="email" autoComplete="email" erro={errors.email?.message} {...register('email')} />
        <Campo rotulo="Senha" type="password" autoComplete="current-password" erro={errors.senha?.message} {...register('senha')} />
        {login.isError && <Aviso>{mensagemDeErro(login.error)}</Aviso>}
        <Botao type="submit" largo carregando={login.isPending}>
          Entrar
        </Botao>
      </form>
      <p className="mt-6 text-sm text-grafite-suave">
        Acesso só do administrador. O e-mail e a senha ficam no arquivo <code>.env</code> do servidor
        (<code>ADMIN_EMAIL</code> e <code>ADMIN_SENHA</code>).
      </p>
    </TelaDeAcesso>
  )
}
