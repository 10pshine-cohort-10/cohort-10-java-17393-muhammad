import { useEffect, useState } from 'react';

function App() {
  const [health, setHealth] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    let ignore = false;

    fetch('/api/health')
      .then((response) => {
        if (!response.ok) {
          throw new Error(`Request failed with status ${response.status}`);
        }
        return response.json();
      })
      .then((data) => {
        if (!ignore) {
          setHealth(data);
          setError(null);
        }
      })
      .catch((err) => {
        if (!ignore) {
          setError(err.message);
          setHealth(null);
        }
      });

    return () => {
      ignore = true;
    };
  }, []);

  return (
    <main style={{ fontFamily: 'sans-serif', padding: '2rem' }}>
      <h1>Contact Management System</h1>
      {error && <p>Backend not reachable: {error}</p>}
      {health && (
        <p>
          Backend status: <strong>{health.status}</strong> ({health.service})
        </p>
      )}
      {!health && !error && <p>Checking backend...</p>}
    </main>
  );
}

export default App;