import { expect, test } from '@playwright/test'
import { devolverPrestamosDe, prestarPorApi } from './apoyo.js'

test.afterEach(async ({ request }) => {
    await devolverPrestamosDe(request, 'Daniela Ospina')
    await devolverPrestamosDe(request, 'Juan Felipe Cárdenas')
    await devolverPrestamosDe(request, 'Santiago Morales')
    await devolverPrestamosDe(request, 'Carlos Andrés Pérez')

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
test('devuelve un libro y muestra la multa por retraso', async ({ page, request }) => {
    await prestarPorApi(request, 'Santiago Morales', 'Clean Code', '2026-12-01')

    await page.goto('/')

    const botonDevolver = page.getByRole('button', {
        name: 'Devolver Clean Code de Santiago Morales',
        exact: true,
    })

    await page.getByLabel('Fecha de devolución', { exact: true }).fill('2026-12-11')
    await botonDevolver.click()

    await expect(page.getByRole('status')).toHaveText(
        'Devolución registrada: Clean Code. Multa: $3.000'
    )
    await expect(botonDevolver).toHaveCount(0)
})

test('muestra un error cuando el libro no tiene ejemplares', async ({ page }) => {
    await page.goto('/')

    await page.getByLabel('Estudiante', { exact: true })
        .selectOption({ label: 'Carlos Andrés Pérez' })
    await page.getByLabel('Libro', { exact: true })
        .selectOption({ label: 'Estructuras de datos en Java' })
    await page.getByLabel('Fecha del préstamo').fill('2026-12-01')
    await page.getByRole('button', { name: 'Prestar', exact: true }).click()

    await expect(page.getByRole('alert')).toHaveText(
        'El libro no tiene ejemplares disponibles'
    )
})
