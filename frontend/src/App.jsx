/*
 * App.jsx — Root Application Component
 *
 * This is the top-level React component rendered into index.html.
 *
 * CURRENT STATE (Phase 2):
 *   A visual confirmation that React + Vite + Tailwind CSS is working.
 *
 * PHASE 5 STATE (Frontend Development):
 *   This component will be replaced with the full application shell:
 *
 *   import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
 *
 *   function App() {
 *     return (
 *       <BrowserRouter>
 *         <AuthProvider>           ← Provides user auth state globally
 *           <Routes>
 *             <Route path="/login"    element={<LoginPage />} />
 *             <Route path="/register" element={<RegisterPage />} />
 *             <Route path="/"         element={<PrivateRoute><DashboardPage /></PrivateRoute>} />
 *             <Route path="/folder/:id" element={<PrivateRoute><FolderPage /></PrivateRoute>} />
 *             <Route path="/trash"    element={<PrivateRoute><TrashPage /></PrivateRoute>} />
 *             <Route path="/starred"  element={<PrivateRoute><StarredPage /></PrivateRoute>} />
 *           </Routes>
 *         </AuthProvider>
 *       </BrowserRouter>
 *     );
 *   }
 */
function App() {
  return (
    <div className="min-h-screen bg-surface-900 text-white flex items-center justify-center">
      <div className="text-center space-y-4 p-8">

        {/* Logo + Title */}
        <div className="flex items-center justify-center gap-3 mb-6">
          <div className="w-12 h-12 bg-primary-600 rounded-2xl flex items-center justify-center text-2xl shadow-lg shadow-primary-600/30">
            ☁️
          </div>
          <h1 className="text-4xl font-bold tracking-tight">
            Cloud<span className="text-primary-400">Drive</span>
          </h1>
        </div>

        {/* Phase status */}
        <div className="bg-surface-800 border border-surface-800 rounded-2xl p-6 max-w-md mx-auto">
          <p className="text-green-400 font-semibold text-lg mb-2">
            ✓ Phase 2 Complete
          </p>
          <p className="text-gray-400 text-sm leading-relaxed">
            React + Vite + Tailwind CSS is configured and working.
            The project skeleton is ready for Phase 3 — Database Design.
          </p>
        </div>

        {/* Stack badges */}
        <div className="flex flex-wrap justify-center gap-2 mt-4">
          {['React 18', 'Vite 5', 'Tailwind CSS 3', 'React Router 6', 'Axios'].map((tech) => (
            <span
              key={tech}
              className="px-3 py-1 text-xs font-medium bg-primary-900/50 text-primary-300 border border-primary-800 rounded-full"
            >
              {tech}
            </span>
          ))}
        </div>

      </div>
    </div>
  );
}

export default App;
