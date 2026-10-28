import time
import json
import threading
from concurrent.futures import ThreadPoolExecutor
import urllib.request
import urllib.error

BASE_URL = "http://localhost:8080"
CONCURRENCY = 100

def run_concurrent_burst(name, request_factory, total_requests=CONCURRENCY):
    print(f"\n=======================================================")
    print(f"🚀 INICIANDO PRUEBA: {name}")
    print(f"👥 Usuarios concurrentes simultáneos: {total_requests}")
    print(f"=======================================================")
    
    barrier = threading.Barrier(total_requests)
    latencies = []
    status_codes = {}
    errors = []
    
    def worker():
        req = request_factory()
        # Esperar a que los 100 hilos estén listos en el punto de partida
        barrier.wait()
        
        t0 = time.perf_counter()
        try:
            with urllib.request.urlopen(req, timeout=10) as resp:
                _ = resp.read()
                code = resp.status
        except urllib.error.HTTPError as e:
            code = e.code
            _ = e.read()
        except Exception as e:
            code = "CONN_ERROR"
            errors.append(str(e))
        t1 = time.perf_counter()
        
        duration_ms = (t1 - t0) * 1000
        latencies.append(duration_ms)
        status_codes[code] = status_codes.get(code, 0) + 1

    start_all = time.perf_counter()
    with ThreadPoolExecutor(max_workers=total_requests) as executor:
        futures = [executor.submit(worker) for _ in range(total_requests)]
        for f in futures:
            f.result()
    total_time = time.perf_counter() - start_all

    latencies.sort()
    avg_latency = sum(latencies) / len(latencies) if latencies else 0
    p50 = latencies[int(len(latencies) * 0.50)] if latencies else 0
    p90 = latencies[int(len(latencies) * 0.90)] if latencies else 0
    p95 = latencies[int(len(latencies) * 0.95)] if latencies else 0
    p99 = latencies[int(len(latencies) * 0.99)] if latencies else 0
    min_l = latencies[0] if latencies else 0
    max_l = latencies[-1] if latencies else 0
    rps = total_requests / total_time if total_time > 0 else 0

    print(f"\n📊 RESULTADOS: {name}")
    print(f"   ⏱️  Tiempo total de ráfaga: {total_time:.3f} s")
    print(f"   ⚡ Throughput: {rps:.2f} peticiones/segundo (RPS)")
    print(f"   📈 Códigos de estado HTTP:")
    for code, count in sorted(status_codes.items(), key=lambda x: str(x[0])):
        status_icon = "✅" if code in [200, 201] else "⚠️" if str(code).startswith("4") else "❌"
        print(f"      {status_icon} HTTP {code}: {count}/{total_requests} ({count/total_requests*100:.1f}%)")
    
    if errors:
        print(f"   ❌ Errores de conexión/timeout: {len(errors)}")
        print(f"      Detalle muestra: {errors[:2]}")

    print(f"   🕒 Tiempos de respuesta (Latencia):")
    print(f"      - Mínimo:  {min_l:.2f} ms")
    print(f"      - Promedio:{avg_latency:.2f} ms")
    print(f"      - p50:     {p50:.2f} ms (50% de usuarios tardaron menos de esto)")
    print(f"      - p90:     {p90:.2f} ms")
    print(f"      - p95:     {p95:.2f} ms (95% de usuarios tardaron menos de esto)")
    print(f"      - Máximo:  {max_l:.2f} ms")

    return {
        "name": name,
        "total": total_requests,
        "total_time": total_time,
        "rps": rps,
        "status_codes": status_codes,
        "errors": len(errors),
        "min": min_l,
        "avg": avg_latency,
        "p50": p50,
        "p95": p95,
        "max": max_l
    }

def main():
    print("=================================================================")
    print("🎯 TEST DE CARGA Y CONCURRENCIA: 100 USUARIOS SIMULTÁNEOS")
    print("🎯 Servidor Objetivo: Spring Boot en http://localhost:8080")
    print("=================================================================")

    # Test 1: Consulta del catálogo de eventos (Lectura masiva a la BD MySQL)
    def req_eventos():
        return urllib.request.Request(f"{BASE_URL}/api/eventos", method="GET")
    
    res1 = run_concurrent_burst("1. Catálogo General (GET /api/eventos)", req_eventos, CONCURRENCY)

    # Pausa de 1 segundo para estabilizar
    time.sleep(1)

    # Test 2: Detalle de evento individual
    def req_evento_detalle():
        return urllib.request.Request(f"{BASE_URL}/api/eventos/6", method="GET")

    res2 = run_concurrent_burst("2. Detalle de Evento ID 6 (GET /api/eventos/6)", req_evento_detalle, CONCURRENCY)

    # Pausa de 1 segundo
    time.sleep(1)

    # Test 3: 100 usuarios consultando SEO/Home o endpoints de navegación
    def req_home():
        return urllib.request.Request(f"{BASE_URL}/api/contacto", method="GET")
    
    # Check if contact or another public endpoint is alive
    def req_mis_entradas_auth():
        # Primero obtenemos un token fresco de login
        login_req = urllib.request.Request(
            f"{BASE_URL}/api/auth/login",
            data=json.dumps({"email": "testuser_load@test.com", "password": "password123"}).encode('utf-8'),
            headers={"Content-Type": "application/json"},
            method="POST"
        )
        with urllib.request.urlopen(login_req) as resp:
            cookie_headers = resp.headers.get_all("Set-Cookie")
            # Extract access_token
            access_token = None
            for c in cookie_headers:
                if "access_token=" in c:
                    access_token = c.split("access_token=")[1].split(";")[0]
                    break
        
        return access_token

    try:
        token = req_mis_entradas_auth()
        def req_authenticated():
            req = urllib.request.Request(f"{BASE_URL}/api/ventas/mis-entradas", method="GET")
            req.add_header("Authorization", f"Bearer {token}")
            return req

        res3 = run_concurrent_burst("3. Usuarios Autenticados (GET /api/ventas/mis-entradas con JWT)", req_authenticated, CONCURRENCY)
    except Exception as e:
        print(f"No se pudo ejecutar test autenticado: {e}")
        res3 = None

    # Verificación final de salud del servidor
    print("\n=======================================================")
    print("🩺 VERIFICANDO ESTADO FINAL DE SPRING BOOT TRAS LA CARGA")
    print("=======================================================")
    try:
        t0 = time.perf_counter()
        with urllib.request.urlopen(f"{BASE_URL}/api/eventos", timeout=5) as resp:
            t1 = time.perf_counter()
            print(f"✅ El servidor respondió con HTTP {resp.status} en {(t1-t0)*1000:.2f} ms")
            print("🎉 ¡SPRING BOOT Y MYSQL SIGUEN 100% OPERATIVOS Y NO SE CAYERON!")
    except Exception as e:
        print(f"❌ El servidor no respondió tras la carga: {e}")

if __name__ == "__main__":
    main()
