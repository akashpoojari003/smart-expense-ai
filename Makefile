REGISTRY ?= diptishegar/expense-tracker

BASE_DIR := backend/expense-tracker-microservices
FRONTEND_DIR := frontend/expense-tracker-frontend

SERVICES := api-gateway auth-service eureka-server expense-service insight-service

.PHONY: \
	build-all release \
	build-frontend push-frontend \
	$(addprefix build-,$(SERVICES)) \
	$(addprefix push-,$(SERVICES))

# ----------------------------
# Build
# ----------------------------

define BUILD_RULE
build-$(1):
	docker build \
		-f $(BASE_DIR)/$(1)/Dockerfile \
		-t $(REGISTRY):$(1) \
		$(BASE_DIR)/$(1)
endef

$(foreach svc,$(SERVICES),$(eval $(call BUILD_RULE,$(svc))))

build-frontend:
	docker build \
		-f $(FRONTEND_DIR)/Dockerfile \
		-t $(REGISTRY):frontend \
		$(FRONTEND_DIR)

build-all: $(addprefix build-,$(SERVICES)) build-frontend

# ----------------------------
# Push ONLY
# ----------------------------

define PUSH_RULE
push-$(1):
	docker push $(REGISTRY):$(1)
endef

$(foreach svc,$(SERVICES),$(eval $(call PUSH_RULE,$(svc))))

push-frontend:
	docker push $(REGISTRY):frontend

release: $(addprefix push-,$(SERVICES)) push-frontend