import { expect, test } from '@playwright/test'
import { devolverPrestamosDe, prestarPorApi } from './apoyo.js'

test.afterEach(async ({ request }) => {
    await devolverPrestamosDe(request, 'Daniela Ospina')
    await devolverPrestamosDe(request, 'Juan Felipe Cárdenas')

})
test('muestra un error al intentar un cuarto préstamo', async ({ page, request }) => {
    const estudiante = 'Juan Felipe Cárdenas'
    const fecha = '2026-12-01'

    await prestarPorApi(request, estudiante, 'Cien años de soledad', fecha)
    await prestarPorApi(request, estudiante, 'Clean Code', fecha)
    await prestarPorApi(request, estudiante, 'Ingeniería de software', fecha)

    await page.goto('/')

    await page.getByLabel('Estudiante', { exact: true }).selectOption({ label: estudiante })
    await page.getByLabel('Libro', { exact: true }).selectOption({ label: 'El túnel' })
    await page.getByLabel('Fecha del préstamo').fill(fecha)
    await page.getByRole('button', { name: 'Prestar', exact: true }).click()

    await expect(page.getByRole('alert')).toHaveText(
        'El estudiante ya tiene 3 préstamos activos'
    )
})
test('registra un préstamo para Daniela Ospina', async ({ page }) => {
    await page.goto('/')

    await page.getByLabel('Estudiante', { exact: true })
        .selectOption({ label: 'Daniela Ospina' })
    await page.getByLabel('Libro', { exact: true })
        .selectOption({ label: 'El túnel' })
    await page.getByLabel('Fecha del préstamo').fill('2026-12-01')
    await page.getByRole('button', { name: 'Prestar', exact: true }).click()

    await expect(page.getByRole('status')).toHaveText(
        'Préstamo registrado: El túnel para Daniela Ospina. Fecha límite: 2026-12-08'
    )
    await expect(page.getByTestId('prestamos-activos')).toContainText('Daniela Ospina')
})