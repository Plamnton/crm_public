/**
 * Punto de entrada del CRM conversacional.
 *
 * <p>Este paquete raíz agrupa toda la aplicación y se divide siguiendo una idea
 * de arquitectura hexagonal:
 *
 * <ul>
 *   <li><b>domain</b>: reglas de negocio puras</li>
 *   <li><b>application</b>: casos de uso y orquestación</li>
 *   <li><b>adapter</b>: entrada/salida hacia HTTP, base de datos, Chatwoot y PDF</li>
 *   <li><b>config</b>: wiring de Spring y configuración técnica</li>
 * </ul>
 */
package com.crm.chatwootcrm;
