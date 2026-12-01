import { createBrowserRouter } from 'react-router'
import { BienvenidaPage } from '../features/auth/pages/BienvenidaPage'
import { MisAportesPage } from '../features/aportes/pages/MisAportesPage'
import { AportesGrupoPage } from '../features/aportes/pages/AportesGrupoPage'
import { LoginPage } from '../features/auth/pages/LoginPage'
import { RutaProtegida } from '../features/auth/components/RutaProtegida'
import { ColectasPage } from '../features/colectas/pages/ColectasPage'
import { InicioPage } from '../features/colectas/pages/InicioPage'
import { IndicePage } from '../features/indices/pages/IndicePage'
import { GrupoPage } from '../features/participantes/pages/GrupoPage'
import { PerfilPage } from '../features/participantes/pages/PerfilPage'
import { AppLayout } from './AppLayout'
import { ErrorPage } from './ErrorPage'
import { GuiaDisenoPage } from './GuiaDisenoPage'
import { RegistroPage } from '../features/auth/pages/RegistroPage'
import { ColectaDetallePage } from '../features/colectas/pages/ColectaDetallePage'
import { ColectasGrupoPage } from '../features/colectas/pages/ColectasGrupoPage'
import { MisHijosPage } from '../features/participantes/pages/MisHijosPage'
import { MisDatosPage } from '../features/participantes/pages/MisDatosPage'
import { VoluntariosPage } from '../features/participantes/pages/VoluntariosPage'
import { MisGruposPage } from '../features/grupos/pages/MisGruposPage'
import { MisHijosCuentaPage } from '../features/participantes/pages/MisHijosCuentaPage'
import { CrearGrupoPage } from '../features/grupos/pages/CrearGrupoPage'
import { VotacionGrupoPage } from '../features/grupos/pages/VotacionGrupoPage'
import { IngresarGrupoPage } from '../features/grupos/pages/IngresarGrupoPage'
import { MisDatosCuentaPage } from '../features/participantes/pages/MisDatosCuentaPage'
import { MisDatosCobroPage } from '../features/participantes/pages/MisDatosCobroPage'
import { AdministracionGrupoPage } from '../features/grupos/pages/AdministracionGrupoPage'
import { AporteColectaGrupoPage } from '../features/aportes/pages/AporteColectaGrupoPage'

export const router = createBrowserRouter([
  // Rutas públicas.
  {
    path: '/',
    element: <BienvenidaPage />,
  },
  {
    path: '/login',
    element: <LoginPage />,
  },
  {
    path: '/registro',
    element: <RegistroPage />,
  },

  // Rutas protegidas.
  {
    element: <RutaProtegida />,
    children: [

      // Nuevo sistema multigrupos.
      {
        path: '/mis-grupos',
        element: <MisGruposPage />,
        errorElement: <ErrorPage />,
      },
      {
        path: '/mi-cuenta/hijos',
        element: <MisHijosCuentaPage />,
        errorElement: <ErrorPage />,
      },
    {
      path: '/mi-cuenta',
      element: <MisDatosCuentaPage />,
      errorElement: <ErrorPage />,
    },
    {
      path: '/mi-cuenta/cobro',
      element: <MisDatosCobroPage />,
      errorElement: <ErrorPage />,
    },

      {
      path: '/crear-grupo',
      element: <CrearGrupoPage />,
      errorElement: <ErrorPage />,
      },
      {
      path: '/ingresar-grupo',
      element: <IngresarGrupoPage />,
      errorElement: <ErrorPage />,
      },

      {
      path: '/grupos/:grupoId',
      element: <VotacionGrupoPage />,
      errorElement: <ErrorPage />,
      },
      {
        path: '/grupos/:grupoId/colectas',
        element: <ColectasGrupoPage />,
        errorElement: <ErrorPage />,
      },
      {
        path: '/grupos/:grupoId/aportes',
        element: <AportesGrupoPage />,
        errorElement: <ErrorPage />,
      },
      {
        path: '/grupos/:grupoId/ciclos/:cicloLectivoId/colectas/:colectaId/aportes',
        element: <AporteColectaGrupoPage />,
        errorElement: <ErrorPage />,
      },
      {
        path: '/grupos/:grupoId/administracion',
        element: <AdministracionGrupoPage />,
        errorElement: <ErrorPage />,
      },

      // Funcionalidades complementarias.
      {
        path: '/',
        element: <AppLayout />,
        errorElement: <ErrorPage />,
        children: [
          { path: 'inicio', element: <InicioPage /> },
          { path: 'colectas', element: <ColectasPage /> },
          { path: 'colectas/:id', element: <ColectaDetallePage /> },
          { path: 'grupo', element: <GrupoPage /> },
          { path: 'perfil', element: <PerfilPage /> },
          { path: 'mis-hijos', element: <MisHijosPage /> },
          { path: 'mis-datos', element: <MisDatosPage /> },
          { path: 'voluntarios', element: <VoluntariosPage /> },
          { path: 'aportes', element: <MisAportesPage /> },
          { path: 'indice', element: <IndicePage /> },
          { path: 'diseno', element: <GuiaDisenoPage /> },
        ],
      },
    ],
  },
])