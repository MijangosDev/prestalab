import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import App from './App.jsx'
import SesionProveedor from './sesion/SesionProveedor.jsx'
import './index.css'

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <SesionProveedor>
      <App />
    </SesionProveedor>
  </StrictMode>,
)
