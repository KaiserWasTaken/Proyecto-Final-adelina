import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import {
  validateForgotPassword,
  validateLogin,
  validatePasswordReset,
  validateProfilePhone,
  validateRegistration,
} from './validation.js'

describe('auth form validation', () => {
  it('accepts an optional international profile phone and rejects invalid formats', () => {
    for (const phone of ['', ' ', '+525512345678', '+15551234567', '+123456789012345']) {
      assert.equal(validateProfilePhone(phone), '')
    }
    for (const phone of ['9511292384', '+0', '+1', '+1234567890123456', '+52 9511292384', '+52abc']) {
      assert.ok(validateProfilePhone(phone), phone)
    }
  })

  it('accepts valid registration details', () => {
    const values = {
      email: 'ana@example.com',
      fullName: 'Ana García',
      password: 'Abcdef1!',
      confirmPassword: 'Abcdef1!',
    }

    assert.deepEqual(validateRegistration(values), {})
  })

  it('rejects invalid email, missing name, weak password, and mismatch', () => {
    const errors = validateRegistration({
      email: 'invalid',
      fullName: ' ',
      password: 'weak',
      confirmPassword: 'different',
    })

    assert.ok(errors.email)
    assert.ok(errors.fullName)
    assert.ok(errors.password)
    assert.ok(errors.confirmPassword)
  })

  it('accepts the minimum password length and rejects passwords over the API limit', () => {
    const values = {
      email: 'ana@example.com',
      fullName: 'Ana',
      password: 'Abcdef1!',
      confirmPassword: 'Abcdef1!',
    }

    assert.deepEqual(validateRegistration(values), {})
    assert.ok(validateRegistration({
      ...values,
      password: `Abcdef1!${'a'.repeat(65)}`,
      confirmPassword: `Abcdef1!${'a'.repeat(65)}`,
    }).password)
  })

  it('requires login credentials without applying registration password rules', () => {
    assert.ok(validateLogin({ email: '', password: '' }).email)
    assert.ok(validateLogin({ email: 'not-an-email', password: 'x' }).email)
    assert.deepEqual(validateLogin({ email: 'ana@example.com', password: 'x' }), {})
  })

  it('validates the email used to request a password reset', () => {
    assert.ok(validateForgotPassword({ email: 'invalid' }).email)
    assert.deepEqual(validateForgotPassword({ email: 'ana@example.com' }), {})
  })

  it('requires a valid reset token, strong matching password, and confirmation', () => {
    assert.ok(validatePasswordReset({}).token)
    assert.ok(validatePasswordReset({
      token: 'reset-token',
      password: 'weak',
      confirmPassword: 'weak',
    }).password)
    assert.ok(validatePasswordReset({
      token: 'reset-token',
      password: 'Strong123!',
      confirmPassword: 'Different123!',
    }).confirmPassword)
    assert.deepEqual(validatePasswordReset({
      token: 'reset-token',
      password: 'Strong123!',
      confirmPassword: 'Strong123!',
    }), {})
  })
})
