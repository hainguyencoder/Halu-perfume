import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import AppRoutes from './routes/AppRoutes.jsx'
import { AuthProvider } from './store/AuthContext.jsx'
import { GioHangProvider } from './store/GioHangContext.jsx'
import { YeuThichProvider } from './store/YeuThichContext.jsx'
import { ThongBaoNhanhProvider } from './store/ThongBaoNhanhContext.jsx'
import { HopThoaiProvider } from './store/HopThoaiContext.jsx'
import './index.css'

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <BrowserRouter>
      <ThongBaoNhanhProvider>
        <HopThoaiProvider>
          <AuthProvider>
            <GioHangProvider>
              <YeuThichProvider>
                <AppRoutes />
              </YeuThichProvider>
            </GioHangProvider>
          </AuthProvider>
        </HopThoaiProvider>
      </ThongBaoNhanhProvider>
    </BrowserRouter>
  </StrictMode>,
)
