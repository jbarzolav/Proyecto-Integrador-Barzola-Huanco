package com.ejemplo.backenduserapi.service;

import com.ejemplo.backenduserapi.dto.PlanPremiumResponse;
import com.ejemplo.backenduserapi.entity.VendedorPlan;
import com.ejemplo.backenduserapi.repository.VendedorPlanRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PlanPremiumService {

    private final VendedorPlanRepository vendedorPlanRepository;

    public PlanPremiumService(VendedorPlanRepository vendedorPlanRepository) {
        this.vendedorPlanRepository = vendedorPlanRepository;
    }

    public PlanPremiumResponse consultarBeneficios() {
        return new PlanPremiumResponse(
                "Plan Premium",
                "Plan orientado a vendedores que desean mejorar la visibilidad de sus productos en PulgaTec.",
                List.of(
                        "Publicaciones destacadas",
                        "Mayor visibilidad de los productos",
                        "Herramientas adicionales para vendedores"
                )
        );
    }

    /**
     * HU 19 - Verifica en la BD que el vendedor tenga el plan Premium activo.
     */
    public boolean esVendedorPremium(Long vendedorId) {
        return vendedorId != null
                && vendedorPlanRepository.findById(vendedorId)
                .map(VendedorPlan::isPremiumActivo)
                .orElse(false);
    }
}
