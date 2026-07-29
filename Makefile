# =============================================================================
# Usage:
#   make build-api-gateway        Build just api-gateway   -> diptishegar/expense-tracker:api-gateway
#   make build-auth-service       Build just auth-service  -> diptishegar/expense-tracker:auth-service
#   make build-eureka-server
#   make build-expense-service
#   make build-insight-service
#   make build-frontend            Build frontend (./frontend/expense-tracker-frontend) -> :frontend
#   make build-all                 Build all five backend services + frontend
#
#   make push-api-gateway          Build + push just api-gateway (requires `docker login` first)
#   make push-frontend
#   make release                   Build + push EVERYTHING, one after another
#
#   make release REGISTRY=diptishegar/expense-tracker    (default, override if needed)
#
# Notes:
#   - Tag = folder/service name, same locally and in the registry (no SHA, no :latest).
#     Every push overwrites that service's tag — fine for now, revisit if you need
#     per-commit rollback later (switch to :<service>-<sha>).
#   - Assumes postgres-init has no Dockerfile (SQL init scripts only) — not built here.
#     Add it to SERVICES below if that's wrong.
# =============================================================================

REGISTRY ?= diptishegar/expense-tracker
BASE_DIR := backend/expense-tracker-microservices
FRONTEND_DIR := frontend/expense-tracker-frontend

SERVICES := api-gateway auth-service eureka-server expense-service insight-service

.PHONY: build-all release build-frontend push-frontend $(addprefix build-,$(SERVICES)) $(addprefix push-,$(SERVICES))

# ---- Build (per backend service) ----
define BUILD_RULE
build-$(1):
	docker build -f $(BASE_DIR)/$(1)/Dockerfile -t $(REGISTRY):$(1) $(BASE_DIR)/$(1)
endef
$(foreach svc,$(SERVICES),$(eval $(call BUILD_RULE,$(svc))))

# ---- Build frontend (different path, not under BASE_DIR) ----
build-frontend:
	docker build -f $(FRONTEND_DIR)/Dockerfile -t $(REGISTRY):frontend $(FRONTEND_DIR)

build-all: $(addprefix build-,$(SERVICES)) build-frontend

# ---- Push (per backend service, builds first) ----
define PUSH_RULE
push-$(1): build-$(1)
	docker push $(REGISTRY):$(1)
endef
$(foreach svc,$(SERVICES),$(eval $(call PUSH_RULE,$(svc))))

# ---- Push frontend ----
push-frontend: build-frontend
	docker push $(REGISTRY):frontend

# ---- Release everything ----
release: $(addprefix push-,$(SERVICES)) push-frontend
