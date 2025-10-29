import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { authAPI } from '../services/api';

function Login() {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const { login } = useAuth();
  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    try {
      const response = await authAPI.login(username, password);
      const userData = response.data;
      login(userData);
      
      // Redirect based on role
      if (userData.role === 'ADMIN') {
        navigate('/admin');
      } else {
        navigate('/user');
      }
    } catch (err) {
      console.error('Login error:', err);
      if (err.code === 'ERR_NETWORK' || !err.response) {
        setError('Cannot connect to server. Please make sure backend is running on port 8080.');
      } else if (err.response?.status === 401) {
        setError('Invalid username or password');
      } else {
        setError(`Login failed: ${err.message || 'Please try again.'}`);
      }
    } finally {
      setLoading(false);
    }
  };

  const handleQuickLogin = async (user, pass) => {
    setUsername(user);
    setPassword(pass);
    setError('');
    setLoading(true);

    try {
      const response = await authAPI.login(user, pass);
      const userData = response.data;
      login(userData);
      
      // Redirect based on role
      if (userData.role === 'ADMIN') {
        navigate('/admin');
      } else {
        navigate('/user');
      }
    } catch (err) {
      console.error('Login error:', err);
      if (err.code === 'ERR_NETWORK' || !err.response) {
        setError('Cannot connect to server. Please make sure backend is running on port 8080.');
      } else if (err.response?.status === 401) {
        setError('Invalid username or password');
      } else {
        setError(`Login failed: ${err.message || 'Please try again.'}`);
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="container">
      <div style={{ 
        maxWidth: '400px', 
        margin: '100px auto',
        background: 'white',
        padding: '40px',
        borderRadius: '12px',
        boxShadow: '0 8px 24px rgba(0, 0, 0, 0.15)'
      }}>
        <h1 className="text-center mb-4" style={{ color: '#667eea' }}>
          🛹 DumbDumb Skateshop
        </h1>
        <h2 className="text-center mb-4" style={{ fontSize: '20px', color: '#6c757d' }}>
          Login to Continue
        </h2>

        {error && (
          <div className="alert alert-error">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label>Username</label>
            <input
              type="text"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              placeholder="Enter username"
              required
            />
          </div>

          <div className="form-group">
            <label>Password</label>
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Enter password"
              required
            />
          </div>

          <button 
            type="submit" 
            className="btn btn-primary" 
            style={{ width: '100%' }}
            disabled={loading}
          >
            {loading ? 'Logging in...' : 'Login'}
          </button>
        </form>

        <div style={{ 
          marginTop: '24px', 
          textAlign: 'center',
          padding: '16px',
          background: '#f8f9fa',
          borderRadius: '8px'
        }}>
          <p style={{ fontSize: '14px', color: '#6c757d' }}>
            Don't have an account?{' '}
            <Link 
              to="/register" 
              style={{ 
                color: '#667eea', 
                textDecoration: 'none',
                fontWeight: '600'
              }}
            >
              Register here
            </Link>
          </p>
        </div>

        <div style={{ marginTop: '16px', padding: '16px', background: '#f8f9fa', borderRadius: '8px' }}>
          <p style={{ fontSize: '14px', marginBottom: '12px', color: '#6c757d', fontWeight: '600' }}>
            Quick Login:
          </p>
          <div style={{ display: 'flex', gap: '8px', flexDirection: 'column' }}>
            <button 
              className="btn btn-secondary" 
              onClick={() => handleQuickLogin('customer', 'COMP5348')}
              style={{ width: '100%', fontSize: '12px' }}
            >
              Customer (customer / COMP5348)
            </button>
            <button 
              className="btn btn-secondary" 
              onClick={() => handleQuickLogin('admin', 'admin123')}
              style={{ width: '100%', fontSize: '12px' }}
            >
              Admin (admin / admin123)
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}

export default Login;




