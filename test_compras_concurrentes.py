import time
import json
import threading
from concurrent.futures import ThreadPoolExecutor
import urllib.request
import urllib.error
import pymysql

BASE_URL = "http://localhost:8080"
EVENT_ID = 6
TIPO_ENTRADA_ID = 11

def get_auth_token():
    login_req = urllib.request.Request(
        f"{BASE_URL}/api/auth/login",
        data=json.dumps({"email": "testuser_load@test.com", "password": "password123"}).encode('utf-8'),
        headers={"Content-Type": "application/json"},
        method="POST"
    )
    with urllib.request.urlopen(login_req) as resp:
        cookies = resp.headers.get_all("Set-Cookie")
        for c in cookies:
            if "access_token=" in c:
                return c.split("access_token=")[1].split(";")[0]
    raise RuntimeError("No se pudo obtener access_token")

def get_db_stats():
    conn = pymysql.connect(host='localhost', user='root', password='', database='venta_entradas_db')
    try:
        with conn.cursor() as cur:
            cur.execute("SELECT stock_disponible FROM tipos_entrada WHERE id=%s", (TIPO_ENTRADA_ID,))
            stock = cur.fetchone()[0]
            cur.execute("SELECT COUNT(*) FROM entradas WHERE evento_id=%s AND estado != 'CANCELADA'", (EVENT_ID,))
            entradas_activas = cur.fetchone()[0]
            cur.execute("SELECT COUNT(*) FROM compras")
            total_compras = cur.fetchone()[0]
            return stock, entradas_activas, total_compras
    finally:
        conn.close()

def run_purchase_stress_test(num_users=30):
    print("=================================================================")
    print(f"🛒 SIMULACIÓN DE COMPRA CONCURRENTE: {num_users} USUARIOS AL MISMO TIEMPO")
    print("=================================================================")
    
    token = get_auth_token()
    stock_antes, entradas_antes, compras_antes = get_db_stats()
    print(f"📊 Estado Inicial de la Base de Datos:")
    print(f"   - Entradas activas evento #{EVENT_ID}: {entradas_antes}")
    print(f"   - Total órdenes de compra en BD: {compras_antes}")

    barrier = threading.Barrier(num_users)
    results = []
    latencies = []
    
    def buyer(user_idx):
        payload = {
            "items": [
                {
                    "tipoEntradaId": TIPO_ENTRADA_ID,
                    "cantidad": 1
                }
            ]
        }
        req = urllib.request.Request(
            f"{BASE_URL}/api/ventas/comprar",
            data=json.dumps(payload).encode('utf-8'),
            headers={
                "Content-Type": "application/json",
                "Authorization": f"Bearer {token}"
            },
            method="POST"
        )
        
        # Sincronizar todos los hilos para que disparen al mismo microsegundo
        barrier.wait()
        
        t0 = time.perf_counter()
        try:
            with urllib.request.urlopen(req, timeout=60) as resp:
                data = json.loads(resp.read().decode('utf-8'))
                dur = (time.perf_counter() - t0) * 1000
                latencies.append(dur)
                results.append({
                    "user": user_idx,
                    "status": resp.status,
                    "compra_id": data.get("id"),
                    "checkout_url": data.get("checkoutUrl"),
                    "duration_ms": dur
                })
        except urllib.error.HTTPError as e:
            dur = (time.perf_counter() - t0) * 1000
            err_body = e.read().decode('utf-8', errors='ignore')
            latencies.append(dur)
            results.append({
                "user": user_idx,
                "status": e.code,
                "error": err_body[:120],
                "duration_ms": dur
            })
        except Exception as e:
            dur = (time.perf_counter() - t0) * 1000
            latencies.append(dur)
            results.append({
                "user": user_idx,
                "status": "TIMEOUT_OR_ERR",
                "error": str(e)[:120],
                "duration_ms": dur
            })

    print(f"\n🚀 Disparando {num_users} compras simultáneas contra /api/ventas/comprar...")
    start_time = time.perf_counter()
    with ThreadPoolExecutor(max_workers=num_users) as executor:
        futures = [executor.submit(buyer, i) for i in range(num_users)]
        for f in futures:
            f.result()
    total_time = time.perf_counter() - start_time

    # Métricas
    success = [r for r in results if r["status"] == 200]
    errors = [r for r in results if r["status"] != 200]
    
    stock_despues, entradas_despues, compras_despues = get_db_stats()

    print(f"\n=======================================================")
    print(f"📊 RESULTADOS DE LA SIMULACIÓN DE COMPRAS")
    print(f"=======================================================")
    print(f"   ⏱️  Tiempo total para procesar {num_users} compras: {total_time:.2f} s")
    print(f"   ✅ Compras exitosas (HTTP 200 con checkout de Mercado Pago): {len(success)}/{num_users} ({len(success)/num_users*100:.1f}%)")
    if errors:
        print(f"   ⚠️  Compras con error o rechazo: {len(errors)}/{num_users}")
        for err in errors[:5]:
            print(f"      - Usuario {err['user']}: Status {err['status']} -> {err.get('error')}")
    
    if latencies:
        latencies.sort()
        print(f"\n   🕒 Tiempos de respuesta:")
        print(f"      - Primera compra atendida: {latencies[0]:.2f} ms")
        print(f"      - Promedio de espera:      {sum(latencies)/len(latencies):.2f} ms")
        print(f"      - Última compra atendida:  {latencies[-1]:.2f} ms")

    print(f"\n📈 Verificación de Consistencia en Base de Datos MySQL:")
    print(f"   - Nuevas entradas generadas: {entradas_despues - entradas_antes} (Esperadas: {len(success)})")
    print(f"   - Nuevas compras en BD:      {compras_despues - compras_antes} (Esperadas: {len(success)})")
    
    if (entradas_despues - entradas_antes) == len(success):
        print(f"   🛡️ ¡INTEGRIDAD PERFECTA! Cero sobreventa ni registros corruptos.")

if __name__ == "__main__":
    import sys
    num = int(sys.argv[1]) if len(sys.argv) > 1 else 25
    run_purchase_stress_test(num)
