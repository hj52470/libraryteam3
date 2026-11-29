import os, hashlib, mysql.connector
from fastapi import FastAPI, HTTPException, Query
from pydantic import BaseModel
from typing import Optional

app = FastAPI(title="Smart Library Archive API", version="4.0")

DB_HOST = os.getenv("DB_HOST", "127.0.0.1")
DB_PORT = int(os.getenv("DB_PORT", "3306"))
DB_NAME = os.getenv("DB_NAME", "library_db")

ROLE_CREDS = {
    "auth":  (os.getenv("DB_AUTH_USER", "library_auth"),  os.getenv("DB_AUTH_PASS", "AUTH_PASSWORD")),
    "app":   (os.getenv("DB_APP_USER", "library_app"),    os.getenv("DB_APP_PASS", "APP_PASSWORD")),
    "admin": (os.getenv("DB_ADMIN_USER", "library_admin"),os.getenv("DB_ADMIN_PASS", "ADMIN_PASSWORD")),
}

def get_conn(role: str = "app"):
    user, password = ROLE_CREDS[role]
    return mysql.connector.connect(host=DB_HOST, port=DB_PORT, database=DB_NAME, user=user, password=password, charset="utf8mb4", autocommit=True)

def hash_pw(raw: str) -> str:
    return hashlib.sha256(raw.encode("utf-8")).hexdigest()

def handle_db_error(e: Exception):
    raise HTTPException(status_code=400, detail=getattr(e, "msg", str(e)))

class RegisterReq(BaseModel):
    login_id: str
    password: str
    name: str

class LoginReq(BaseModel):
    login_id: str
    password: str

class LoanCheckoutReq(BaseModel):
    member_id: int
    copy_id: int

class LoanActionReq(BaseModel):
    member_id: int
    loan_id: int

class ReserveReq(BaseModel):
    member_id: int
    book_id: int

class ReserveCancelReq(BaseModel):
    member_id: int
    reservation_id: int

class AdminBookReq(BaseModel):
    actor_member_id: int
    title: str
    author: str
    publisher: Optional[str] = None
    category: Optional[str] = None

class AdminCopyReq(BaseModel):
    actor_member_id: int
    book_id: int

class AdminAssignReq(BaseModel):
    actor_member_id: int
    reservation_id: int
    copy_id: int

@app.get("/api/health")
def health():
    return {"status": "ok"}

@app.get("/api/auth/check-id")
def check_login_id(login_id: str = Query(...)):
    conn = get_conn("auth")
    try:
        cur = conn.cursor(dictionary=True)
        cur.callproc("sp_member_check_login_id", [login_id])
        rows = [r for res in cur.stored_results() for r in res.fetchall()]
        return rows[0] if rows else {"is_duplicate": 0}
    except Exception as e:
        handle_db_error(e)
    finally:
        conn.close()

@app.post("/api/auth/register")
def register(req: RegisterReq):
    conn = get_conn("auth")
    try:
        conn.autocommit = False
        cur = conn.cursor()
        res_args = cur.callproc("sp_member_register", [req.login_id, hash_pw(req.password), req.name, 0])
        conn.commit()
        return {"member_id": res_args[3], "login_id": req.login_id, "name": req.name, "role": "USER"}
    except Exception as e:
        conn.rollback()
        handle_db_error(e)
    finally:
        conn.close()

@app.post("/api/auth/login")
def login(req: LoginReq):
    conn = get_conn("auth")
    try:
        cur = conn.cursor(dictionary=True)
        cur.callproc("sp_member_login_lookup", [req.login_id])
        rows = [r for res in cur.stored_results() for r in res.fetchall()]
        if not rows:
            raise HTTPException(status_code=401, detail="존재하지 않는 아이디입니다.")
        user = rows[0]
        stored_pw = user.get("password_hash") or user.get("password") or ""
        if stored_pw != hash_pw(req.password) and stored_pw != req.password:
            raise HTTPException(status_code=401, detail="비밀번호가 일치하지 않습니다.")
        return {"member_id": user["member_id"], "login_id": user["login_id"], "name": user["name"], "role": user["role"]}
    except HTTPException:
        raise
    except Exception as e:
        handle_db_error(e)
    finally:
        conn.close()

@app.get("/api/members/{member_id}/profile")
def member_profile(member_id: int):
    conn = get_conn("app")
    try:
        cur = conn.cursor(dictionary=True)
        cur.callproc("sp_member_profile", [member_id])
        rows = [r for res in cur.stored_results() for r in res.fetchall()]
        if not rows:
            raise HTTPException(status_code=404, detail="회원 정보를 찾을 수 없습니다.")
        return rows[0]
    except HTTPException:
        raise
    except Exception as e:
        handle_db_error(e)
    finally:
        conn.close()

@app.get("/api/books")
def search_books(keyword: Optional[str] = None, category: Optional[str] = None, book_id: Optional[int] = None):
    conn = get_conn("app")
    try:
        cur = conn.cursor(dictionary=True)
        cur.callproc("sp_book_search", [keyword, category, book_id])
        return [r for res in cur.stored_results() for r in res.fetchall()]
    except Exception as e:
        handle_db_error(e)
    finally:
        conn.close()

@app.get("/api/books/{book_id}/copies")
def book_copies(book_id: int):
    conn = get_conn("app")
    try:
        cur = conn.cursor(dictionary=True)
        cur.callproc("sp_book_copies", [book_id])
        return [r for res in cur.stored_results() for r in res.fetchall()]
    except Exception as e:
        handle_db_error(e)
    finally:
        conn.close()

@app.post("/api/loans/checkout")
def loan_checkout(req: LoanCheckoutReq):
    conn = get_conn("app")
    try:
        cur = conn.cursor()
        res_args = cur.callproc("sp_loan_checkout", [req.member_id, req.copy_id, 0])
        return {"loan_id": res_args[2], "status": "LOANED"}
    except Exception as e:
        handle_db_error(e)
    finally:
        conn.close()

@app.post("/api/loans/return")
def loan_return(req: LoanActionReq):
    conn = get_conn("app")
    try:
        cur = conn.cursor()
        cur.callproc("sp_loan_return", [req.member_id, req.loan_id])
        return {"status": "RETURNED"}
    except Exception as e:
        handle_db_error(e)
    finally:
        conn.close()

@app.post("/api/loans/extend")
def loan_extend(req: LoanActionReq):
    conn = get_conn("app")
    try:
        cur = conn.cursor()
        cur.callproc("sp_loan_extend", [req.member_id, req.loan_id])
        return {"status": "EXTENDED"}
    except Exception as e:
        handle_db_error(e)
    finally:
        conn.close()

@app.get("/api/members/{member_id}/loans")
def member_loans(member_id: int, state: str = "ALL"):
    conn = get_conn("app")
    try:
        cur = conn.cursor(dictionary=True)
        cur.callproc("sp_member_loan_history", [member_id, state])
        return [r for res in cur.stored_results() for r in res.fetchall()]
    except Exception as e:
        handle_db_error(e)
    finally:
        conn.close()

@app.post("/api/reservations")
def reservation_request(req: ReserveReq):
    conn = get_conn("app")
    try:
        cur = conn.cursor()
        res_args = cur.callproc("sp_reservation_request", [req.member_id, req.book_id, 0])
        return {"reservation_id": res_args[2], "status": "ACTIVE"}
    except Exception as e:
        handle_db_error(e)
    finally:
        conn.close()

@app.post("/api/reservations/cancel")
def reservation_cancel(req: ReserveCancelReq):
    conn = get_conn("app")
    try:
        cur = conn.cursor()
        cur.callproc("sp_reservation_cancel", [req.member_id, req.reservation_id])
        return {"status": "CANCELLED"}
    except Exception as e:
        handle_db_error(e)
    finally:
        conn.close()

@app.get("/api/members/{member_id}/reservations")
def member_reservations(member_id: int, state: str = "ALL"):
    conn = get_conn("app")
    try:
        cur = conn.cursor(dictionary=True)
        cur.callproc("sp_member_reservation_history", [member_id, state])
        return [r for res in cur.stored_results() for r in res.fetchall()]
    except Exception as e:
        handle_db_error(e)
    finally:
        conn.close()

@app.get("/api/admin/dashboard")
def admin_dashboard(actor_member_id: int = Query(...)):
    conn = get_conn("admin")
    try:
        cur = conn.cursor(dictionary=True)
        cur.callproc("sp_admin_dashboard", [actor_member_id])
        rows = [r for res in cur.stored_results() for r in res.fetchall()]
        return rows[0] if rows else {}
    except Exception as e:
        handle_db_error(e)
    finally:
        conn.close()

@app.get("/api/admin/popular-books")
def admin_popular_books(actor_member_id: int = Query(...), top_ranks: int = 5):
    conn = get_conn("admin")
    try:
        cur = conn.cursor(dictionary=True)
        cur.callproc("sp_admin_popular_books", [actor_member_id, top_ranks])
        return [r for res in cur.stored_results() for r in res.fetchall()]
    except Exception as e:
        handle_db_error(e)
    finally:
        conn.close()

@app.post("/api/admin/books")
def admin_add_book(req: AdminBookReq):
    conn = get_conn("admin")
    try:
        conn.autocommit = False
        cur = conn.cursor()
        res_args = cur.callproc("sp_admin_add_book", [req.actor_member_id, req.title, req.author, req.publisher, req.category, 0])
        conn.commit()
        return {"book_id": res_args[5]}
    except Exception as e:
        conn.rollback()
        handle_db_error(e)
    finally:
        conn.close()

@app.post("/api/admin/copies")
def admin_add_copy(req: AdminCopyReq):
    conn = get_conn("admin")
    try:
        conn.autocommit = False
        cur = conn.cursor()
        res_args = cur.callproc("sp_admin_add_copy", [req.actor_member_id, req.book_id, 0])
        conn.commit()
        return {"copy_id": res_args[2]}
    except Exception as e:
        conn.rollback()
        handle_db_error(e)
    finally:
        conn.close()

@app.get("/api/admin/loans")
def admin_loans(actor_member_id: int = Query(...), overdue_only: int = 0):
    conn = get_conn("admin")
    try:
        cur = conn.cursor(dictionary=True)
        cur.callproc("sp_admin_active_loans", [actor_member_id, overdue_only])
        return [r for res in cur.stored_results() for r in res.fetchall()]
    except Exception as e:
        handle_db_error(e)
    finally:
        conn.close()

@app.get("/api/admin/reservations")
def admin_reservations(actor_member_id: int = Query(...), state: str = "WAITING"):
    conn = get_conn("admin")
    try:
        cur = conn.cursor(dictionary=True)
        cur.callproc("sp_admin_reservation_list", [actor_member_id, state])
        return [r for res in cur.stored_results() for r in res.fetchall()]
    except Exception as e:
        handle_db_error(e)
    finally:
        conn.close()

@app.get("/api/admin/assignable-copies")
def admin_assignable_copies(actor_member_id: int = Query(...), book_id: Optional[int] = None):
    conn = get_conn("admin")
    try:
        cur = conn.cursor(dictionary=True)
        cur.callproc("sp_admin_assignable_copies", [actor_member_id, book_id])
        return [r for res in cur.stored_results() for r in res.fetchall()]
    except Exception as e:
        handle_db_error(e)
    finally:
        conn.close()

@app.post("/api/admin/reservations/assign")
def admin_assign_reservation(req: AdminAssignReq):
    conn = get_conn("admin")
    try:
        cur = conn.cursor()
        cur.callproc("sp_admin_assign_reservation", [req.actor_member_id, req.reservation_id, req.copy_id])
        return {"status": "ASSIGNED"}
    except Exception as e:
        handle_db_error(e)
    finally:
        conn.close()
