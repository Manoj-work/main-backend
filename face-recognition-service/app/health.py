from fastapi import APIRouter
from fastapi.responses import JSONResponse
from app.database import users_col

router = APIRouter()


@router.get("/health/liveness")
async def liveness():
    return JSONResponse(content={"status": "UP"})


@router.get("/health/readiness")
async def readiness():
    try:
        users_col.database.client.admin.command('ping')
        return JSONResponse(content={"status": "UP"})
    except Exception as e:
        return JSONResponse(
            status_code=500,
            content={"status": "DOWN", "error": str(e)}
        )
